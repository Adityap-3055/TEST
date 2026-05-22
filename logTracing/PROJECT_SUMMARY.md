# Project Summary — AOP + Structured Logging + Correlation IDs

## What Was Built

A **production-ready Spring Boot microservice** demonstrating:

1. ✅ **Structured JSON Logging** — Every log line is a JSON object with consistent fields
2. ✅ **Correlation ID / Trace ID** — Unique ID tracks requests across services
3. ✅ **MDC Integration** — Correlation ID automatically on every log line (no manual passing)
4. ✅ **Header Propagation** — Outbound HTTP calls include the correlation ID automatically
5. ✅ **Aspect-Oriented Programming** — Automatic method-level entry/exit/exception logging WITHOUT cluttering code

---

## Files Created

### Documentation
- **README.md** — Comprehensive overview, architecture, example logs
- **DEMO.md** — 9-step walkthrough with curl commands
- **QUICK_REFERENCE.md** — Copy-paste test commands & troubleshooting
- **run.bat** — Quick-start script (build/run/clean)

### Application Code
```
src/main/java/com/example/logtracing/
├── LogTracingApplication.java           Entry point (@SpringBootApplication)
├── filter/
│   └── CorrelationIdFilter.java         Extracts/generates ID → MDC
├── config/
│   └── RestTemplateConfig.java          RestTemplate bean + interceptor
├── aspect/
│   ├── Traced.java                      Custom annotation
│   └── TracingAspect.java               AOP aspect (entry/exit/exception logging)
├── service/
│   └── BusinessService.java             Service with @Traced methods
└── controller/
    └── TraceController.java             REST endpoints
```

### Configuration
```
src/main/resources/
├── logback-spring.xml                   Logstash JSON logging
└── application.properties                Spring config
```

### Build
- **pom.xml** — Maven (Spring Boot, AOP, Logback encoder)
- **target/log-tracing-0.0.1-SNAPSHOT.jar** — Built executable (✓ Ready)

---

## Key Components Explained

### 1. CorrelationIdFilter (Servlet Filter)
- Runs on EVERY HTTP request
- Reads `X-Correlation-ID` header or generates UUID
- Stores in MDC: `MDC.put("correlationId", id)`
- Echoes in response header
- Clears MDC in `finally` (prevents thread pool leakage)

### 2. TracingAspect (AOP)
- Intercepts all methods annotated with `@Traced`
- Logs method ENTRY with arguments
- Executes method
- Logs method EXIT with return value & timing
- Catches exceptions, logs them, re-throws
- **All logs automatically include `correlationId` from MDC**

### 3. RestTemplateConfig
- Declares `RestTemplate` bean
- Registers `ClientHttpRequestInterceptor`
- Interceptor reads `correlationId` from MDC
- Injects as `X-Correlation-ID` header on outbound calls
- Downstream services receive same trace ID

### 4. BusinessService
- Multiple methods decorated with `@Traced`
- Examples: `checkInventory()`, `calculatePrice()`, `processPayment()`, `processOrder()`
- Normal business logic (no logging code needed!)
- AOP handles all entry/exit/exception logging

### 5. logback-spring.xml
- Configures `LogstashEncoder`
- Outputs one JSON object per log line
- Automatically includes all MDC fields (`correlationId`)
- Service name, timestamp, level, logger, thread all included

---

## How MDC Makes This Work

Without MDC, you'd have to pass the correlation ID everywhere:
```java
// ❌ OLD WAY - manual passing
log.info("Processing {}", correlationId);
service.doWork(correlationId);  // explicit parameter
```

With MDC, it's automatic:
```java
// ✅ NEW WAY - MDC handles it
MDC.put("correlationId", id);        // store once
log.info("Processing");              // logs include correlationId!
service.doWork();                    // no need to pass it
// MDC.remove() when done
```

The `LogstashEncoder` automatically includes all MDC fields in the JSON output:
```json
{
  "timestamp": "...",
  "level": "INFO",
  "message": "Processing",
  "correlationId": "abc-123",        ← automatically added!
  "service": "log-tracing-service"
}
```

---

## Test It Yourself

### Quick Start (3 commands)
```bash
cd C:\Users\B15962\ProgPractice\logTracing
mvn clean compile
mvn spring-boot:run
```

### In another terminal, run tests
```bash
# Simple
curl http://localhost:8080/api/health

# With correlation ID
curl -H "X-Correlation-ID: my-trace" http://localhost:8080/api/health

# Full AOP demo
curl -X POST http://localhost:8080/api/process-order \
  -H "Content-Type: application/json" \
  -H "X-Correlation-ID: order-001" \
  -d '{"orderId":"O1","customerId":"C1","productId":"P1","quantity":5,"unitPrice":10}'

# Exception handling in AOP
curl http://localhost:8080/api/demo-aop-exception/INVALID_METHOD \
  -H "X-Correlation-ID: exc-demo"
```

See **QUICK_REFERENCE.md** for more examples & curl commands.

---

## Learning Resources in the Code

### @Traced Annotation
Shows how to create custom annotations for AOP:
```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Traced {
    String value() default "";
    String description() default "";
}
```

### @Around Advice
Demonstrates the most powerful AOP advice type:
```java
@Around("@annotation(Traced)")
public Object traceMethodExecution(ProceedingJoinPoint joinPoint) throws Throwable {
    log.info("TRACE_ENTRY: ...");
    long start = System.currentTimeMillis();
    try {
        Object result = joinPoint.proceed();
        log.info("TRACE_EXIT: result={}, durationMs={}", result, elapsed);
        return result;
    } catch (Throwable e) {
        log.error("TRACE_EXCEPTION: ...", e);
        throw e;
    }
}
```

### ClientHttpRequestInterceptor
Shows how to wrap HTTP calls:
```java
return (request, body, execution) -> {
    String correlationId = MDC.get("correlationId");
    if (correlationId != null) {
        request.getHeaders().add("X-Correlation-ID", correlationId);
    }
    return execution.execute(request, body);
};
```

### Servlet Filter
Demonstrates request/response lifecycle:
```java
public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) 
        throws IOException, ServletException {
    try {
        MDC.put("correlationId", extractOrGenerate(req));
        chain.doFilter(req, res);
    } finally {
        MDC.remove("correlationId");
    }
}
```

---

## Production Checklist

- ✅ Structured JSON logging
- ✅ Correlation ID propagation
- ✅ MDC automatic context
- ✅ Thread-safe cleanup
- ✅ Exception handling in AOP
- ✅ Timing measurements
- ⚠️ TODO: Ship logs to aggregator (ELK, Splunk, Datadog, CloudWatch)
- ⚠️ TODO: Add distributed tracing client (Jaeger, Zipkin, AWS X-Ray)
- ⚠️ TODO: Request/response body logging (separate appender)
- ⚠️ TODO: Trace sampling for high-volume scenarios
- ⚠️ TODO: Sensitive data masking

---

## Architecture

```
HTTP Request
    ↓
CorrelationIdFilter ← Generates/extracts correlation ID
    ↓ MDC.put()
RestController ← Logs with automatic correlation ID
    ↓
@Service with @Traced methods
    ↓
TracingAspect intercepts (AOP) ← TRACE_ENTRY logged
    ↓
Business logic executed
    ↓
TracingAspect logs exit ← TRACE_EXIT or TRACE_EXCEPTION
    ↓
Optional outbound HTTP call
    ↓
RestTemplateInterceptor ← Reads MDC, adds header
    ↓
Response returned with X-Correlation-ID header echoed
    ↓
CorrelationIdFilter.finally ← MDC.remove()
```

---

## Files Overview

| File | Lines | Purpose |
|------|-------|---------|
| pom.xml | 57 | Maven dependencies + build config |
| LogTracingApplication.java | 11 | Spring Boot entry point |
| CorrelationIdFilter.java | 63 | Extract/generate/store correlation ID |
| RestTemplateConfig.java | 53 | Configure RestTemplate with interceptor |
| Traced.java | 19 | Custom annotation for AOP |
| TracingAspect.java | 62 | AOP advice for method tracing |
| BusinessService.java | 124 | Service layer with @Traced methods |
| TraceController.java | 154 | REST endpoints |
| logback-spring.xml | 37 | Logback config with LogstashEncoder |
| application.properties | 5 | Spring config |
| **TOTAL** | **~585** | Production-ready demo |

---

## Next Steps

1. **Run it:** See QUICK_REFERENCE.md for test commands
2. **Understand it:** Read README.md for architecture details
3. **Extend it:** 
   - Add more `@Traced` methods
   - Add custom MDC fields
   - Integrate with distributed tracing
4. **Deploy it:**
   - Build JAR: `mvn clean package`
   - Run: `java -jar target/log-tracing-0.0.1-SNAPSHOT.jar`
   - Ship logs to aggregator (ELK, Datadog, etc.)

---

## Questions?

Read the code comments — they explain WHY each piece is there!

```java
// Example: CorrelationIdFilter.java
public void doFilter(...) throws IOException, ServletException {
    HttpServletRequest  httpReq  = (HttpServletRequest)  request;
    HttpServletResponse httpResp = (HttpServletResponse) response;

    try {
        // --- 1. Extract or generate the correlation ID ---
        String correlationId = httpReq.getHeader(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
            // ...
        }

        // --- 2. Put ID in MDC so all loggers in this thread see it ---
        MDC.put(CORRELATION_ID_MDC_KEY, correlationId);

        // --- 3. Echo the ID back to the caller ---
        httpResp.setHeader(CORRELATION_ID_HEADER, correlationId);

        // --- 4. Continue the filter chain ---
        chain.doFilter(request, response);

    } finally {
        // --- 5. Always clean up MDC to prevent leakage across requests ---
        MDC.remove(CORRELATION_ID_MDC_KEY);
    }
}
```

Each section has a clear purpose and explanation!

---

## Summary

You now have a **complete, working example** of how to implement:
- ✅ Structured JSON logging for machine parsing
- ✅ Correlation IDs for distributed tracing
- ✅ MDC for automatic context propagation
- ✅ AOP for cross-cutting concerns (logging without cluttering code)
- ✅ Header propagation for service-to-service tracing

Perfect for:
- Microservices architectures
- DevOps/Cloud deployments
- Log aggregation pipelines
- Debugging distributed systems
- **Learning Spring, Logback, and AOP patterns!**

---

**Project Status:** ✅ **READY TO RUN**

Build: `mvn clean package`  
Run: `mvn spring-boot:run`  
Test: See QUICK_REFERENCE.md

