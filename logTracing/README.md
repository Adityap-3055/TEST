# Microservice Logging & Tracing Demo — Complete Overview

This demonstration shows **production-ready patterns** for distributed microservices:

1. ✅ **Structured JSON Logging** — Every log line is JSON with consistent fields
2. ✅ **Correlation ID / Trace ID** — Unique identifier follows requests across services
3. ✅ **MDC (Mapped Diagnostic Context)** — Correlation ID automatically on every log line
4. ✅ **Header Propagation** — Outbound calls automatically include the Correlation ID
5. ✅ **Aspect-Oriented Programming** — Automatic method-level entry/exit/exception logging

---

## Technologies Used

| Component | Technology |
|-----------|-----------|
| **Framework** | Spring Boot 3.2.5 |
| **Logging** | SLF4J + Logback |
| **Structured Logs** | logstash-logback-encoder (JSON output) |
| **HTTP Client** | RestTemplate |
| **AOP** | Spring AOP + AspectJ |
| **Java Version** | 17+ |

---

## How It Works: The Flow

```
┌─────────────────────────────────────────────────────────────────────┐
│ Incoming HTTP Request (with or without X-Correlation-ID header)    │
└────────────────────────────┬────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│ CorrelationIdFilter                                                 │
│  • Reads X-Correlation-ID header (or generates UUID)               │
│  • Stores in MDC under key "correlationId"                         │
│  • Echoes header back in response                                  │
└────────────────────────────┬────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│ TraceController                                                      │
│  • Logs via SLF4J: log.info("...message...")                        │
│  • correlationId automatically included in JSON (from MDC)          │
│  • Calls BusinessService methods (which are @Traced)               │
└────────────────────────────┬────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│ TracingAspect (AOP)                                                 │
│  @Around("@annotation(Traced)")                                    │
│  • BEFORE: Log method entry + arguments                            │
│  • EXECUTE: Run the actual method                                  │
│  • AFTER: Log exit + return value + timing                         │
│  • ON EXCEPTION: Log exception details + stack trace               │
│  ✓ All logs include correlationId from MDC!                        │
└────────────────────────────┬────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│ BusinessService (@Traced methods)                                   │
│  • @Traced public void checkInventory() { ... }                    │
│  • @Traced public double calculatePrice() { ... }                  │
│  • @Traced public PaymentResult processPayment() { ... }           │
│  • @Traced public OrderResult processOrder() { ... }               │
└────────────────────────────┬────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│ RestTemplate (for outbound calls)                                   │
│  • ClientHttpRequestInterceptor reads correlationId from MDC        │
│  • Injects X-Correlation-ID header on every outbound request       │
│  • Downstream service receives same trace ID                       │
└────────────────────────────┬────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│ logback-spring.xml (Structured Logging)                             │
│  • LogstashEncoder converts every log to JSON                       │
│  • Includes: timestamp, level, logger, message, thread              │
│  • PLUS all MDC fields (correlationId)!                             │
│  • Output: {"timestamp":"...", "level":"...", ...                  │
│            "correlationId":"abc-123", ...}                         │
└─────────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│ Finally: MDC.remove() in CorrelationIdFilter.finally block         │
│  • Prevents threading issues in servlet container thread pools     │
│  • Ready for next request on the same thread                       │
└─────────────────────────────────────────────────────────────────────┘
```

---

## Example Log Output (JSON)

### Single Request Trace

```bash
curl -H "X-Correlation-ID: order-001" \
  -X POST http://localhost:8080/api/process-order \
  -H "Content-Type: application/json" \
  -d '{"orderId":"ORD-123", "customerId":"C1", "productId":"P1", "quantity":5, "unitPrice":10.0}'
```

**Console Output (each line is a separate JSON object):**

```json
{"timestamp":"2026-05-21T14:30:01.000+0000","level":"INFO","logger":"com.example.logtracing.controller.TraceController","message":"Processing order request: orderId=ORD-123","correlationId":"order-001","service":"log-tracing-service"}

{"timestamp":"2026-05-21T14:30:01.001+0000","level":"INFO","logger":"com.example.logtracing.aspect.TracingAspect","message":"TRACE_ENTRY: method=checkInventory, args=[P1, 5], description=Verify inventory availability","correlationId":"order-001","service":"log-tracing-service"}

{"timestamp":"2026-05-21T14:30:01.002+0000","level":"DEBUG","logger":"com.example.logtracing.service.BusinessService","message":"Checking inventory for productId=P1, quantity=5","correlationId":"order-001","service":"log-tracing-service"}

{"timestamp":"2026-05-21T14:30:01.003+0000","level":"INFO","logger":"com.example.logtracing.aspect.TracingAspect","message":"TRACE_EXIT: method=checkInventory, result=true, durationMs=2","correlationId":"order-001","service":"log-tracing-service"}

{"timestamp":"2026-05-21T14:30:01.004+0000","level":"INFO","logger":"com.example.logtracing.aspect.TracingAspect","message":"TRACE_ENTRY: method=calculatePrice, args=[ORD-123, 5, 10.0], description=Calculate order pricing with discounts","correlationId":"order-001","service":"log-tracing-service"}

{"timestamp":"2026-05-21T14:30:01.005+0000","level":"INFO","logger":"com.example.logtracing.aspect.TracingAspect","message":"TRACE_EXIT: method=calculatePrice, result=50.0, durationMs=1","correlationId":"order-001","service":"log-tracing-service"}

{"timestamp":"2026-05-21T14:30:01.006+0000","level":"INFO","logger":"com.example.logtracing.controller.TraceController","message":"Order processing completed successfully: orderId=ORD-123","correlationId":"order-001","service":"log-tracing-service"}
```

**Observations:**
- Every JSON object includes `"correlationId":"order-001"` ✓
- Entry and exit points are clear: `TRACE_ENTRY` → method code → `TRACE_EXIT`
- Execution times are logged in milliseconds (`durationMs`)
- Context (service name, logger name) is always present
- Easy to parse, aggregate, and search in ELK / CloudWatch / Datadog

---

## File-by-File Breakdown

### 1. `pom.xml`
Defines Maven dependencies:
- `spring-boot-starter-web` — Spring MVC + embedded Tomcat
- `spring-boot-starter-aop` — Spring AOP framework
- `aspectjrt` — AspectJ runtime (needed for `MethodSignature`, etc.)
- `logstash-logback-encoder` — JSON logging

### 2. `LogTracingApplication.java`
```java
@SpringBootApplication
public class LogTracingApplication {
    public static void main(String[] args) {
        SpringApplication.run(LogTracingApplication.class, args);
    }
}
```
Entry point. Scans `com.example.logtracing` and all subpackages for `@Component`, `@Service`, `@Configuration`, etc.

### 3. `CorrelationIdFilter.java` → `src/main/java/.../filter/`
- Implements `Filter`
- `@Component` so Spring registers it automatically
- `@Order(1)` ensures it runs first
- **On every request:**
  1. Reads `X-Correlation-ID` header → uses it OR generates UUID
  2. `MDC.put("correlationId", id)` — makes it available to all loggers on this thread
  3. Echoes header in response: `response.setHeader(CORRELATION_ID_HEADER, id)`
  4. `chain.doFilter()` — continues to next filter
- **In finally block:**
  5. `MDC.remove()` — prevents thread-pool contamination

### 4. `RestTemplateConfig.java` → `src/main/java/.../config/`
- `@Configuration` class
- Declares a `RestTemplate` `@Bean`
- Registers `ClientHttpRequestInterceptor` that:
  - Reads `correlationId` from MDC
  - If present, adds `X-Correlation-ID` header to every outbound request
- **Result:** Downstream services automatically receive the trace ID

### 5. `Traced.java` → `src/main/java/.../aspect/`
- Custom annotation: `@Traced`
- `@Target(ElementType.METHOD)` — marks methods
- `@Retention(RetentionPolicy.RUNTIME)` — available at runtime for AOP
- Optional attributes: `value` (method name), `description` (business purpose)

### 6. `TracingAspect.java` → `src/main/java/.../aspect/`
- `@Aspect` + `@Component`
- `@Around("@annotation(com.example.logtracing.aspect.Traced)") public Object traceMethodExecution(ProceedingJoinPoint joinPoint)`
- **Logic:**
  1. Extract method name, arguments
  2. Log `TRACE_ENTRY` with args
  3. Record `startTime = System.currentTimeMillis()`
  4. Execute: `result = joinPoint.proceed()`
  5. Calculate `durationMs = System.currentTimeMillis() - startTime`
  6. Log `TRACE_EXIT` with result and timing
- **Exception handling:**
  - Catch `Throwable`
  - Log `TRACE_EXCEPTION` with message + stack trace
  - Re-throw so the exception propagates normally

### 7. `BusinessService.java` → `src/main/java/.../service/`
- `@Service` — Spring instantiates and injects
- Contains multiple methods decorated with `@Traced`:
  - `checkInventory(productId, quantity)` — returns boolean
  - `calculatePrice(orderId, quantity, unitPrice)` — returns double
  - `processPayment(orderId, method, amount)` — throws on invalid → demonstrates exception logging
  - `processOrder(orderId, customerId)` — returns OrderResult
- Each method includes business logic PLUS the TracingAspect intercepts them

### 8. `TraceController.java` → `src/main/java/.../controller/`
- `@RestController` + `@RequestMapping("/api")`
- Endpoints:
  - `GET /api/health` — simple health check
  - `GET /api/trace` — demonstrates basic correlation ID logging + downstream call
  - `POST /api/process-order` — full workflow: calls multiple @Traced BusinessService methods
  - `GET /api/demo-aop-exception/{paymentMethod}` — triggers exception in a @Traced method
- Dependency injection: `RestTemplate`, `BusinessService`

### 9. `logback-spring.xml` → `src/main/resources/`
- Spring Boot's Logback configuration
- Defines `JSON_CONSOLE` appender using `LogstashEncoder`
- `LogstashEncoder` automatically:
  - Converts each log to a single JSON object
  - Includes: timestamp, level, thread, logger, message
  - **Includes all MDC fields** (so `correlationId` appears on every log!)
  - Includes `service` from Spring property `spring.application.name`
- Root logger set to `INFO`; `com.example.logtracing` set to `DEBUG` for more detail

### 10. `application.properties` → `src/main/resources/`
- `spring.application.name=log-tracing-service` — included in JSON logs
- `server.port=8080` — HTTP port
- `logging.level.*` — controls log verbosity

---

## Running the Demo

1. **Build:**
   ```bash
   cd logTracing
   mvn clean compile
   ```

2. **Run:**
   ```bash
   mvn spring-boot:run
   ```

3. **In another terminal, try the endpoints:** (see DEMO.md for full instructions)
   ```bash
   # Auto-generated correlation ID
   curl http://localhost:8080/api/health
   
   # Custom correlation ID + full order workflow with AOP tracing
   curl -X POST http://localhost:8080/api/process-order \
     -H "Content-Type: application/json" \
     -H "X-Correlation-ID: my-order-trace" \
     -d '{"orderId":"ORD-1","customerId":"C1","productId":"P1","quantity":5,"unitPrice":10}'
   
   # Trigger exception logging in AOP
   curl http://localhost:8080/api/demo-aop-exception/INVALID_METHOD \
     -H "X-Correlation-ID: exception-trace"
   ```

---

## Key Takeaways

| Feature | Benefit |
|---------|---------|
| **MDC + JSON Logging** | Correlation ID appears on every line automatically — no manual passing |
| **Filter-based Correlation** | Single place to extract/generate/validate correlation ID |
| **RestTemplate Interceptor** | Downstream calls inherit trace ID — enables service-to-service tracing |
| **AOP @Traced Annotation** | Automatic entry/exit logging without cluttering business code |
| **Structured JSON Output** | Machine-readable, easy to parse, aggregate, and search in log aggregators |
| **Thread-Safe MDC Cleanup** | `finally: MDC.remove()` prevents leakage in servlet thread pools |

---

## Production Ready?

✅ **Yes!** This pattern is used by:
- Netflix (Zuul, Eureka)
- Uber (Jaeger tracing)
- Microservices following the **12-Factor App** methodology

**Next steps for production:**
- Add distributed tracing (Jaeger, Zipkin, AWS X-Ray) instead of just logging
- Ship logs to ELK, Splunk, Datadog, CloudWatch for centralized analysis
- Add context propagation across async calls (WebClient, async methods)
- Implement request/response body logging (in a separate appender to keep main logs clean)
- Add trace sampling (don't trace 100% of requests in high-volume scenarios)

