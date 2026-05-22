# Log Tracing Demo — Step-by-Step Guide

A walkthrough of the **Structured JSON Logging + Correlation ID Propagation + Aspect-Oriented Programming** Spring Boot microservice.

---

## Prerequisites

| Tool | Version |
|------|---------|
| Java | 17+ |
| Maven | 3.8+ |
| curl / Postman | any |

---

## Project Structure

```
logTracing/
├── pom.xml
└── src/main/
    ├── java/com/example/logtracing/
    │   ├── LogTracingApplication.java           ← Entry point
    │   ├── filter/
    │   │   └── CorrelationIdFilter.java         ← Extracts/generates Correlation ID → MDC
    │   ├── config/
    │   │   └── RestTemplateConfig.java          ← Propagates Correlation ID on outbound calls
    │   ├── aspect/
    │   │   ├── Traced.java                      ← @Traced annotation for AOP interception
    │   │   └── TracingAspect.java               ← AOP aspect for automatic method-level logging
    │   ├── service/
    │   │   └── BusinessService.java             ← Service methods with @Traced annotation
    │   └── controller/
    │       └── TraceController.java             ← REST endpoints, calls @Traced methods
    └── resources/
        ├── logback-spring.xml                   ← Structured JSON log config
        └── application.properties
```

---

## Step 1 — Build the Project

```bash
cd logTracing
mvn clean compile
```

**Expected output:** `BUILD SUCCESS` with no errors.

---

## Step 2 — Start the Application

```bash
mvn spring-boot:run
```

**Expected:** The app starts on `http://localhost:8080`.  
Because `logback-spring.xml` is active, **all startup logs appear as JSON objects** in the console, for example:

```json
{
  "timestamp": "2026-05-20T10:00:00.000+0000",
  "level": "INFO",
  "logger": "com.example.logtracing.LogTracingApplication",
  "message": "Started LogTracingApplication in 1.8 seconds",
  "service": "log-tracing-service"
}
```

---

## Step 3 — Demo 1: Auto-Generated Correlation ID

Call the endpoint **without** supplying a Correlation ID header:

```bash
curl -i http://localhost:8080/api/trace
```

### What to observe

**Response headers** — the server echoes back the generated ID:
```
X-Correlation-ID: 3f6a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c
```

**Response body:**
```json
{
  "status": "ok",
  "correlationId": "3f6a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c"
}
```

**Console logs** — every line shares the **same** `correlationId`:
```json
{"timestamp":"...","level":"DEBUG","message":"No X-Correlation-ID header found – generated new correlationId: 3f6a1b2c-...","correlationId":"3f6a1b2c-...","service":"log-tracing-service"}
{"timestamp":"...","level":"INFO","message":"Received /api/trace request","correlationId":"3f6a1b2c-...","service":"log-tracing-service"}
{"timestamp":"...","level":"INFO","message":"Processing business logic for correlationId=3f6a1b2c-...","correlationId":"3f6a1b2c-...","service":"log-tracing-service"}
{"timestamp":"...","level":"INFO","message":"Finished processing /api/trace request","correlationId":"3f6a1b2c-...","service":"log-tracing-service"}
```

> **Key point:** `correlationId` is stored in **MDC** by `CorrelationIdFilter` — no extra work is needed in the logger calls; it appears on every line automatically.

---

## Step 4 — Demo 2: Passing Your Own Correlation ID

Call the endpoint **with** a custom `X-Correlation-ID` header:

```bash
curl -i -H "X-Correlation-ID: my-trace-id-xyz" http://localhost:8080/api/trace
```

### What to observe

**Response headers:**
```
X-Correlation-ID: my-trace-id-xyz
```

**Console logs** — your supplied ID flows through every log line:
```json
{"timestamp":"...","level":"DEBUG","message":"Received X-Correlation-ID header: my-trace-id-xyz","correlationId":"my-trace-id-xyz","service":"log-tracing-service"}
{"timestamp":"...","level":"INFO","message":"Received /api/trace request","correlationId":"my-trace-id-xyz","service":"log-tracing-service"}
```

> **Key point:** The `CorrelationIdFilter` **reuses** the incoming header value instead of generating a new UUID — enabling end-to-end tracing across multiple services.

---

## Step 5 — Demo 3: Header Propagation to Downstream Service

The `RestTemplate` is configured with a `ClientHttpRequestInterceptor` that reads `correlationId` from MDC and injects it as `X-Correlation-ID` on every outbound HTTP call.

The `/api/trace` endpoint calls `https://httpbin.org/headers` (a public echo service) to demonstrate this.

```bash
curl -H "X-Correlation-ID: propagation-demo-123" http://localhost:8080/api/trace
```

### What to observe in the logs

```json
{"level":"INFO","message":"Calling downstream service – header will be propagated automatically","correlationId":"propagation-demo-123"}
{"level":"INFO","message":"Downstream responded with status=200 OK","correlationId":"propagation-demo-123"}
```

**What httpbin.org echoes back** (visible if you inspect the downstream call):
```json
{
  "headers": {
    "X-Correlation-Id": "propagation-demo-123",
    ...
  }
}
```

> **Key point:** `RestTemplateConfig` reads the ID from MDC at call time — **no manual header passing** is needed in business code.

---

## Step 6 — Demo 4: Health Endpoint

```bash
curl http://localhost:8080/api/health
```

**Response:**
```json
{"status": "UP"}
```

**Log:**
```json
{"level":"INFO","message":"Health check requested","correlationId":"<generated-uuid>","service":"log-tracing-service"}
```

---

## Step 7 — Verify MDC Isolation Between Requests

Send two concurrent requests with different IDs to confirm MDC does not leak between threads:

```bash
curl -H "X-Correlation-ID: request-A" http://localhost:8080/api/trace &
curl -H "X-Correlation-ID: request-B" http://localhost:8080/api/trace &
```

In the console, all log lines for **request-A** will show `"correlationId":"request-A"` and all for **request-B** will show `"correlationId":"request-B"` — proving that `MDC.remove()` in the `finally` block prevents cross-request contamination.

---

## Step 8 — Demo 5: Aspect-Oriented Programming (AOP) for Automatic Method Tracing

This is the NEW feature! The `TracingAspect` intercepts all methods annotated with `@Traced` and automatically logs:
- **Method entry** with arguments
- **Execution time** in milliseconds
- **Return value**
- **Exceptions** (with stack trace)

All logs **automatically include the `correlationId`** from MDC.

### 8a. Simple Order Processing with AOP Tracing

```bash
curl -i -X POST http://localhost:8080/api/process-order \
  -H "Content-Type: application/json" \
  -H "X-Correlation-ID: order-trace-001" \
  -d '{
    "orderId": "ORD-12345",
    "customerId": "CUST-67890",
    "productId": "PROD-xyz",
    "quantity": 5,
    "unitPrice": 25.99
  }'
```

### What to observe in the logs

Every `@Traced` method in `BusinessService` now has automatic entry/exit logging:

```json
{"level":"INFO","message":"TRACE_ENTRY: method=checkInventory, args=[PROD-xyz, 5], description=Verify inventory availability","correlationId":"order-trace-001"}
{"level":"DEBUG","message":"Checking inventory for productId=PROD-xyz, quantity=5","correlationId":"order-trace-001"}
{"level":"DEBUG","message":"Inventory check result: available=true","correlationId":"order-trace-001"}
{"level":"INFO","message":"TRACE_EXIT: method=checkInventory, result=true, durationMs=1","correlationId":"order-trace-001"}

{"level":"INFO","message":"TRACE_ENTRY: method=calculatePrice, args=[ORD-12345, 5, 25.99], description=Calculate order pricing with discounts","correlationId":"order-trace-001"}
{"level":"DEBUG","message":"Calculating price for quantity=5, unitPrice=25.99","correlationId":"order-trace-001"}
{"level":"DEBUG","message":"Final price calculated: 129.95","correlationId":"order-trace-001"}
{"level":"INFO","message":"TRACE_EXIT: method=calculatePrice, result=129.95, durationMs=0","correlationId":"order-trace-001"}

{"level":"INFO","message":"TRACE_ENTRY: method=processPayment, args=[ORD-12345, CREDIT_CARD, 129.95], description=Process payment for order","correlationId":"order-trace-001"}
{"level":"DEBUG","message":"Processing payment method=CREDIT_CARD, amount=129.95","correlationId":"order-trace-001"}
{"level":"DEBUG","message":"Payment processed successfully for amount=129.95","correlationId":"order-trace-001"}
{"level":"INFO","message":"TRACE_EXIT: method=processPayment, result=PaymentResult{...}, durationMs=0","correlationId":"order-trace-001"}

{"level":"INFO","message":"TRACE_ENTRY: method=processOrder, args=[ORD-12345, CUST-67890], description=Process a customer order","correlationId":"order-trace-001"}
{"level":"DEBUG","message":"Processing order ORD-12345 for customer CUST-67890","correlationId":"order-trace-001"}
{"level":"DEBUG","message":"Order validation completed for orderId=ORD-12345","correlationId":"order-trace-001"}
{"level":"INFO","message":"TRACE_EXIT: method=processOrder, result=OrderResult{...}, durationMs=100","correlationId":"order-trace-001"}
```

> **Key point:** Notice every `TRACE_ENTRY`, `TRACE_EXIT`, and business logic log includes **the same `correlationId`**. This is automatic — no manual MDC management in the service code!

### Response

```json
{
  "status": "order_processed",
  "order": {
    "orderId": "ORD-12345",
    "status": "PROCESSED",
    "customerId": "CUST-67890"
  },
  "payment": {
    "orderId": "ORD-12345",
    "status": "SUCCESS",
    "amount": 129.95
  },
  "totalPrice": 129.95
}
```

---

## Step 9 — Demo 6: AOP Exception Handling

The `TracingAspect` also logs exceptions automatically. Try an invalid payment method:

```bash
curl -i http://localhost:8080/api/demo-aop-exception/INVALID_METHOD \
  -H "X-Correlation-ID: exception-demo-002"
```

### What to observe in the logs

```json
{"level":"INFO","message":"TRACE_ENTRY: method=processPayment, args=[ORDER-999, INVALID_METHOD, 99.99], description=Process payment for order","correlationId":"exception-demo-002"}
{"level":"DEBUG","message":"Processing payment method=INVALID_METHOD, amount=99.99","correlationId":"exception-demo-002"}
{"level":"ERROR","message":"TRACE_EXCEPTION: method=processPayment, exception=Payment method not supported, durationMs=0","correlationId":"exception-demo-002","exception":"java.lang.RuntimeException: Payment method not supported\n\tat com.example.logtracing.service.BusinessService.processPayment(BusinessService.java:74)\n..."}
```

> **Key point:** The exception is logged automatically with:
> - Method name
> - Exception message
> - Execution time
> - Full stack trace
> - **AND the correlationId** so you can trace back to the original request!

---

## AOP Concepts Demonstrated

| Concept | Implementation | Example |
|---------|----------------|---------|
| **Pointcut** | `@annotation(com.example.logtracing.aspect.Traced)` | Matches all `@Traced` methods |
| **Advice Type** | `@Around` | Wraps method execution before & after |
| **Entry Logging** | `TRACE_ENTRY` with arguments | Method called with args logged |
| **Exit Logging** | `TRACE_EXIT` with return value & timing | Result and duration logged |
| **Exception Handling** | `TRACE_EXCEPTION` with stack trace | Exceptions caught and logged with context |
| **MDC Integration** | Automatic via `LogstashEncoder` | `correlationId` on every log line |



## Architecture Summary

```
Incoming HTTP Request
        │
        ▼
┌──────────────────────────────┐
│    CorrelationIdFilter       │  1. Read X-Correlation-ID header
│                              │     (or generate UUID if absent)
│    MDC.put("correlationId")  │  2. Store in MDC for this thread
└──────────────┬───────────────┘
               │
               ▼
┌──────────────────────────────┐
│    TraceController           │  3. Every log() call auto-includes
│    log.info("...")           │     correlationId from MDC in JSON
└──────────────┬───────────────┘
               │
               ▼
┌──────────────────────────────┐
│  RestTemplate Interceptor    │  4. Reads MDC → injects header on
│    X-Correlation-ID →        │     all outbound HTTP calls
│    downstream service        │
└──────────────┬───────────────┘
               │
               ▼
┌──────────────────────────────┐
│    CorrelationIdFilter       │  5. MDC.remove() in finally block
│    finally: MDC.remove()     │     prevents thread-pool leakage
└──────────────────────────────┘
```

---

## Key Classes Reference

| Class | Role |
|-------|------|
| `CorrelationIdFilter` | Reads/generates Correlation ID, writes to MDC, echoes in response header, clears MDC after request |
| `RestTemplateConfig` | `ClientHttpRequestInterceptor` that propagates MDC value as outbound header |
| `Traced` (annotation) | Marks methods for AOP interception and automatic tracing |
| `TracingAspect` | `@Around` advice that intercepts `@Traced` methods; logs entry/exit/timing/exceptions with MDC context |
| `BusinessService` | Service layer with `@Traced` methods (checkInventory, calculatePrice, processPayment, processOrder) |
| `TraceController` | REST endpoints; calls `@Traced` methods to demonstrate AOP + MDC |
| `logback-spring.xml` | `LogstashEncoder` outputs one JSON object per log line; MDC fields included automatically |

---

## Troubleshooting

| Symptom | Fix |
|---------|-----|
| Logs appear as plain text | Ensure `logback-spring.xml` is in `src/main/resources` and `spring-boot-starter-logging` is on the classpath (included by default with `spring-boot-starter-web`) |
| `correlationId` missing from logs | Check that `CorrelationIdFilter` is picked up as a `@Component` and the package is under the base package scanned by `@SpringBootApplication` |
| Downstream call skipped | Expected if there is no internet access; the interceptor still works on any reachable service — swap the URL in `TraceController` |
| `MDC` leaking between requests | Confirm the `finally: MDC.remove()` block is present in `CorrelationIdFilter` |
| `TRACE_ENTRY` / `TRACE_EXIT` logs not appearing | Ensure `TracingAspect` is a `@Component` and in a package scanned by `@SpringBootApplication`. Also verify `spring-boot-starter-aop` and `aspectjrt` are in `pom.xml`. |
| AOP not intercepting methods | Confirm the method is annotated with `@Traced` and is **public** (AOP proxies require public methods) |

---

## Advanced: Custom AOP Annotations

You can create additional annotations and intercept them similarly:

```java
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Timed {
    String value() default "";
}
```

Then add another `@Aspect` to measure performance, cache results, retry on failure, etc. — all while keeping the correlation ID flowing through the entire call stack!

