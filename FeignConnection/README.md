# OpenFeign Interservice Communication Demo

This workspace contains two Spring Boot services:

- `provider` (port `8081`): simulates a downstream catalog service.
- `consumer` (port `8080`): calls provider via OpenFeign with retry + timeout + fallback + circuit breaker.

## What is demonstrated

- OpenFeign-based interservice communication.
- Explicit timeout configuration (connect + read timeout).
- Retries for transient downstream failures (`429`, `502`, `503`, `504`).
- Fallback responses when downstream calls keep failing.
- Circuit breaker to stop hammering an unhealthy downstream dependency.
- Centralized exception handling with readable API errors.

## Project layout

- `pom.xml` - parent multi-module Maven build.
- `provider/` - downstream service.
- `consumer/` - upstream service using Feign.
- `scripts/demo.ps1` - small PowerShell harness to call demo scenarios.

## Run locally

Open two terminals from the project root.

Terminal 1:

```powershell
mvn -pl provider spring-boot:run
```

Terminal 2:

```powershell
mvn -pl consumer spring-boot:run
```

## Demo calls

### 1) Normal success

```powershell
Invoke-RestMethod "http://localhost:8080/api/orders/sku-123?requestId=ok-1"
```

### 2) Retry then success

Provider fails first 2 attempts; Feign retries up to 3 attempts.

```powershell
Invoke-RestMethod "http://localhost:8080/api/orders/sku-123?requestId=retry-1&failUntil=2"
```

### 3) Timeout path

Provider sleeps 3 seconds while Feign read timeout is 2 seconds.

```powershell
Invoke-RestMethod "http://localhost:8080/api/orders/sku-123?requestId=slow-1&delayMs=3000"
```

You should get a degraded `OrderResponse` with `orderStatus=CREATED_WITH_FALLBACK`.

### 4) Circuit breaker path

Run repeated failing calls. Once the breaker opens, subsequent calls return fallback quickly without another downstream HTTP call.

```powershell
./scripts/demo.ps1
```

## Run tests (consumer)

```powershell
mvn -pl consumer test
```

## Notes for learning

- `CatalogFeignConfiguration` defines timeout and retry behavior.
- `CatalogErrorDecoder` controls which HTTP statuses are retryable.
- `CatalogClientFallbackFactory` defines degraded responses used by OpenFeign fallback.
- `application.yml` enables Feign circuit breaker and Resilience4j settings.
- `GlobalExceptionHandler` still handles non-fallback exceptions and unexpected failures.

