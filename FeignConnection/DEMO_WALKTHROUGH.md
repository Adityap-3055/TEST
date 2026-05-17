# OpenFeign Demo – Step-by-Step Walkthrough

This guide walks you through every scenario that this demo covers, explains what is happening inside the code at each step, and shows the exact commands to run and expected responses.

---

## Architecture at a Glance

```
┌─────────────────────────────┐         ┌─────────────────────────────┐
│      consumer (port 8080)   │         │      provider (port 8081)   │
│                             │         │                             │
│  OrderController            │         │  CatalogController          │
│       │                     │ Feign   │       │                     │
│  OrderFacade ───────────────┼────────►│  /api/catalog/{sku}         │
│       │                     │         │       │                     │
│  CatalogClient (Feign)      │         │  Supports:                  │
│  - Timeout: 1s / 2s         │         │  - Normal response          │
│  - Retry: 3 attempts        │         │  - Simulated delay          │
│  - Circuit Breaker          │         │  - Simulated transient fail  │
│  - Fallback Factory         │         │                             │
│  - GlobalExceptionHandler   │         │                             │
└─────────────────────────────┘         └─────────────────────────────┘
```

**Request flow:**
`Browser / curl / PS` → `GET /api/orders/{sku}` → `OrderController` → `OrderFacade` → `CatalogClient` (Feign) → `Provider`

---

## Prerequisites

- Java 17+ installed
- Maven 3.8+
- Two terminal windows

---

## Step 1 – Build the project

Open a terminal in the project root and run:

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStore=$env:USERPROFILE\.m2\local-cacerts -Djavax.net.ssl.trustStorePassword=changeit"
mvn -s settings-local.xml clean package -DskipTests
```

Expected output:
```
[INFO] BUILD SUCCESS
```

---

## Step 2 – Start the Provider service

Open **Terminal 1** and run:

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStore=$env:USERPROFILE\.m2\local-cacerts -Djavax.net.ssl.trustStorePassword=changeit"
mvn -s settings-local.xml -pl provider spring-boot:run
```

Wait until you see:
```
Started ProviderApplication on port 8081
```

**What this service does:**
- Exposes `GET /api/catalog/{sku}`
- Accepts optional query params:
  - `requestId` – used to track retry attempts per request
  - `delayMs` – sleeps for this many milliseconds before responding (simulates slowness)
  - `failUntil` – returns HTTP 503 for the first N calls for the same `requestId` (simulates flakiness)

---

## Step 3 – Start the Consumer service

Open **Terminal 2** and run:

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStore=$env:USERPROFILE\.m2\local-cacerts -Djavax.net.ssl.trustStorePassword=changeit"
mvn -s settings-local.xml -pl consumer spring-boot:run
```

Wait until you see:
```
Started ConsumerApplication on port 8080
```

**What this service does:**
- Exposes `GET /api/orders/{sku}`
- Internally calls the provider via `CatalogClient` (OpenFeign)
- Applies retries, timeout, fallback, and circuit breaker before returning a response

---

## Step 4 – Scenario 1: Happy Path

Open **Terminal 3** (new window) for all demo calls.

```powershell
Invoke-RestMethod "http://localhost:8080/api/orders/sku-100?requestId=demo-1" | ConvertTo-Json -Depth 6
```

**Expected response:**
```json
{
  "orderId": "order-xxxxxxxx-...",
  "sku": "sku-100",
  "orderStatus": "CREATED",
  "requestId": "demo-1",
  "catalogItem": {
    "sku": "sku-100",
    "stockState": "IN_STOCK",
    "attempt": 1,
    "requestId": "demo-1",
    "servedAt": "2026-..."
  }
}
```

**What happened:**
1. `OrderController` received the request.
2. `OrderFacade` called `CatalogClient.getCatalogItem()`.
3. Feign made an HTTP GET to `http://localhost:8081/api/catalog/sku-100`.
4. Provider replied on attempt 1 with `IN_STOCK`.
5. `OrderFacade` returned `orderStatus=CREATED`.

---

## Step 5 – Scenario 2: Retry then Success

```powershell
Invoke-RestMethod "http://localhost:8080/api/orders/sku-100?requestId=demo-2&failUntil=2" | ConvertTo-Json -Depth 6
```

**Expected response:**
```json
{
  "orderStatus": "CREATED",
  "catalogItem": {
    "stockState": "IN_STOCK",
    "attempt": 3
  }
}
```

**What happened:**
1. Provider received the call and replied HTTP 503 on attempt 1 (because `failUntil=2`).
2. `CatalogErrorDecoder` saw `503` → returned a `RetryableException`.
3. Feign's `Retryer.Default(200ms, 1000ms, 3)` intercepted the exception → waited 200ms → retried.
4. Provider replied HTTP 503 again on attempt 2.
5. Feign retried once more after ~400ms.
6. Provider replied HTTP 200 on attempt 3 (failUntil exhausted).
7. `orderStatus=CREATED` — the caller never saw any of this.

**Retry config in `CatalogFeignConfiguration.java`:**
```java
return new Retryer.Default(200, 1000, 3); // period, maxPeriod, maxAttempts
```

**Retryable statuses in `CatalogErrorDecoder.java`:**
```java
private static final Set<Integer> RETRIABLE_STATUSES = Set.of(429, 502, 503, 504);
```

---

## Step 6 – Scenario 3: All Retries Fail → Fallback

```powershell
Invoke-RestMethod "http://localhost:8080/api/orders/sku-100?requestId=demo-3&failUntil=999" | ConvertTo-Json -Depth 6
```

**Expected response:**
```json
{
  "orderStatus": "CREATED_WITH_FALLBACK",
  "catalogItem": {
    "stockState": "FALLBACK",
    "attempt": -1,
    "requestId": "demo-3"
  }
}
```

**What happened:**
1. Provider returned 503 for all 3 Feign attempts.
2. After 3 failures, Feign's circuit breaker / fallback factory fired.
3. `CatalogClientFallbackFactory.create(cause)` was called with the exception.
4. It returned a synthetic `CatalogItemResponse(stockState="FALLBACK", attempt=-1)`.
5. `OrderFacade` saw `FALLBACK` stock state → set `orderStatus=CREATED_WITH_FALLBACK`.

**The fallback in `CatalogClientFallbackFactory.java`:**
```java
return (sku, requestId, delayMs, failUntil) -> new CatalogItemResponse(
    sku, "FALLBACK", -1, requestId, Instant.now().toString()
);
```

---

## Step 7 – Scenario 4: Timeout → Fallback

```powershell
Invoke-RestMethod "http://localhost:8080/api/orders/sku-100?requestId=demo-4&delayMs=3000" | ConvertTo-Json -Depth 6
```

**Expected response:**
```json
{
  "orderStatus": "CREATED_WITH_FALLBACK",
  "catalogItem": {
    "stockState": "FALLBACK",
    "attempt": -1
  }
}
```

**What happened:**
1. Provider received the call but slept for 3000ms before responding.
2. Feign's read timeout is **2 seconds** — it threw a `SocketTimeoutException` at ~2s.
3. Feign retried up to 3 times (each timed out around 2s).
4. After all retries exhausted, the fallback factory fired.
5. Caller received a graceful degraded response.

**Timeout config in `CatalogFeignConfiguration.java`:**
```java
return new Request.Options(
    1, TimeUnit.SECONDS,  // connect timeout
    2, TimeUnit.SECONDS,  // read timeout
    true
);
```

---

## Step 8 – Scenario 5: Non-Retryable Error (4xx)

```powershell
try {
  Invoke-RestMethod "http://localhost:8080/api/orders/sku-100" | ConvertTo-Json -Depth 6
} catch {
  $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
  $reader.BaseStream.Position = 0; $reader.DiscardBufferedData()
  Write-Host $reader.ReadToEnd()
}
```

(Note: `requestId` is intentionally omitted — the provider requires it.)

**Expected response (HTTP 502):**
```json
{
  "timestamp": "2026-...",
  "code": "DOWNSTREAM_ERROR",
  "message": "Catalog service error: status=400, method=...",
  "path": "/api/orders/sku-100",
  "upstreamStatus": 400
}
```

**What happened:**
1. Consumer called provider without `requestId`.
2. Provider returned HTTP 400 Bad Request.
3. `CatalogErrorDecoder` saw `400` — not in the retryable set — returned `DownstreamServiceException`.
4. Feign did **not** retry.
5. The fallback factory's `create(cause)` was called with the `DownstreamServiceException`.
6. The factory inspects the cause type — since it is a `DownstreamServiceException` (a permanent client error), it **re-throws it** instead of returning a `FALLBACK` response.
7. `GlobalExceptionHandler` caught `DownstreamServiceException` → returned HTTP 502 with a structured JSON error.

> ⚠️ **Why this check is critical:** When `spring.cloud.openfeign.circuitbreaker.enabled=true`, the fallback factory is invoked for ALL exceptions — including non-transient ones. Without checking the cause type, a `400 Bad Request` would silently produce a `CREATED_WITH_FALLBACK` response, hiding the real client error.

**The guard in `CatalogClientFallbackFactory.java`:**
```java
if (cause instanceof DownstreamServiceException dse) {
    // Re-throw — this is a permanent error, not a transient one
    return (sku, requestId, delayMs, failUntil) -> { throw dse; };
}
// Only return FALLBACK for transient failures (timeouts, 503s, circuit open)
```

---

## Step 9 – Scenario 6: Circuit Breaker Opens

Run this block in one go. It fires 7 calls all designed to fail, and you will observe the circuit breaker opening after enough failures accumulate.

```powershell
for ($i = 1; $i -le 7; $i++) {
    $result = Invoke-RestMethod "http://localhost:8080/api/orders/sku-cb?requestId=cb-$i&failUntil=999"
    Write-Host "Call $i => orderStatus=$($result.orderStatus), stockState=$($result.catalogItem.stockState)"
    Start-Sleep -Milliseconds 300
}
```

**Expected output:**
```
Call 1 => orderStatus=CREATED_WITH_FALLBACK, stockState=FALLBACK
Call 2 => orderStatus=CREATED_WITH_FALLBACK, stockState=FALLBACK
Call 3 => orderStatus=CREATED_WITH_FALLBACK, stockState=FALLBACK
Call 4 => orderStatus=CREATED_WITH_FALLBACK, stockState=FALLBACK
Call 5 => orderStatus=CREATED_WITH_FALLBACK, stockState=FALLBACK
Call 6 => orderStatus=CREATED_WITH_FALLBACK, stockState=FALLBACK  ← circuit opens here
Call 7 => orderStatus=CREATED_WITH_FALLBACK, stockState=FALLBACK  ← no HTTP call made
```

Watch Terminal 1 (provider logs) — after the breaker opens, provider stops receiving requests.

**Circuit breaker config in `application.yml`:**
```yaml
resilience4j:
  circuitbreaker:
    configs:
      default:
        slidingWindowSize: 10           # last 10 calls evaluated
        minimumNumberOfCalls: 5         # needs at least 5 calls before evaluating
        failureRateThreshold: 50        # open if ≥50% failed
        waitDurationInOpenState: 10s    # stays open for 10 seconds
        permittedNumberOfCallsInHalfOpenState: 3
```

---

## Step 10 – Run the automated demo script

The `scripts/demo.ps1` file runs all scenarios in sequence:

```powershell
.\scripts\demo.ps1
```

---

## Step 11 – Run tests

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStore=$env:USERPROFILE\.m2\local-cacerts -Djavax.net.ssl.trustStorePassword=changeit"
mvn -s settings-local.xml -pl consumer test
```

The tests use `MockWebServer` to simulate the provider and verify:
- Retry then success
- Fallback after all retries fail
- Circuit breaker opens after repeated failures

---

## Key Classes Summary

| Class | Module | Purpose |
|---|---|---|
| `CatalogController` | provider | Exposes `/api/catalog/{sku}`, supports `delayMs` and `failUntil` for demo scenarios |
| `CatalogClient` | consumer | OpenFeign interface that calls the provider |
| `CatalogFeignConfiguration` | consumer | Configures **timeout** (1s connect / 2s read) and **retry** (3 attempts, 200ms–1s backoff) |
| `CatalogErrorDecoder` | consumer | Maps `429/502/503/504` → `RetryableException`; other errors → `DownstreamServiceException` |
| `CatalogClientFallbackFactory` | consumer | Provides a degraded `FALLBACK` response when retries are exhausted or circuit is open |
| `OrderFacade` | consumer | Calls `CatalogClient`, detects `FALLBACK` state, adjusts `orderStatus` accordingly |
| `GlobalExceptionHandler` | consumer | Converts Feign / downstream exceptions into structured JSON HTTP error responses |

---

## Resilience Pattern Decision Tree

```
Feign makes HTTP call
        │
        ▼
   HTTP 4xx (non-retriable)?
   └── YES → DownstreamServiceException → GlobalExceptionHandler → 502 JSON error
        │
        NO
        ▼
   HTTP 429/502/503/504 or Timeout?
   └── YES → RetryableException
                │
                ▼
         Retry budget left?
         ├── YES → wait → retry from top
         └── NO → Fallback Factory fires
                       │
                       ▼
              Circuit breaker OPEN?
              ├── NO  → CREATED_WITH_FALLBACK returned
              └── YES → fast fallback (no HTTP call at all)
                          → CREATED_WITH_FALLBACK returned
```

