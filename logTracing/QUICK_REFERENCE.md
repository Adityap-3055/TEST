# Quick Reference — Commands & Testing

## Quick Start

```bash
# 1. Build the project
cd C:\Users\B15962\ProgPractice\logTracing
mvn clean compile

# 2. Run the application
mvn spring-boot:run

# 3. In another terminal, test an endpoint
curl -i http://localhost:8080/api/health
```

### Or use the batch script:
```bash
.\run.bat run      # Start the app
.\run.bat build    # Just compile
.\run.bat jar      # Build standalone JAR
.\run.bat clean    # Clean artifacts
.\run.bat help     # Show help
```

---

## Endpoints & Test Commands

### 1. Health Check
```bash
curl -i http://localhost:8080/api/health
```
**Expected:** `{"status": "UP"}`
**Logs:** Single log line with auto-generated correlation ID

---

### 2. Basic Trace with Auto-Generated Correlation ID
```bash
curl -i http://localhost:8080/api/trace
```
**What happens:**
- No `X-Correlation-ID` header → UUID generated
- UUID echoed in response header
- All logs include that UUID in `correlationId` field

**Response:**
```json
{
  "status": "ok",
  "correlationId": "<generated-uuid>"
}
```

---

### 3. Trace with Custom Correlation ID
```bash
curl -i -H "X-Correlation-ID: my-order-trace-001" http://localhost:8080/api/trace
```
**What happens:**
- Header used as-is (no UUID generation)
- Same ID flows through all logs
- Echoed in response header

**Response:**
```json
{
  "status": "ok",
  "correlationId": "my-order-trace-001"
}
```

---

### 4. Full Order Processing (Demonstrates AOP)
```bash
curl -i -X POST http://localhost:8080/api/process-order \
  -H "Content-Type: application/json" \
  -H "X-Correlation-ID: order-flow-demo" \
  -d '{
    "orderId": "ORD-12345",
    "customerId": "CUST-001",
    "productId": "PROD-ABC",
    "quantity": 5,
    "unitPrice": 29.99
  }'
```

**What happens:**
1. CorrelationIdFilter captures `X-Correlation-ID` → stores in MDC
2. Controller logs request received
3. **AOP intercepts BusinessService calls:**
   - `checkInventory()` → TRACE_ENTRY, business logic, TRACE_EXIT (all with correlationId)
   - `calculatePrice()` → same AOP flow
   - `processPayment()` → same AOP flow
   - `processOrder()` → same AOP flow
4. Controller logs result
5. **All logs include the same correlationId**

**Response:**
```json
{
  "status": "order_processed",
  "order": {
    "orderId": "ORD-12345",
    "status": "PROCESSED",
    "customerId": "CUST-001"
  },
  "payment": {
    "orderId": "ORD-12345",
    "status": "SUCCESS",
    "amount": 129.95
  },
  "totalPrice": 129.95
}
```

**Sample Console Logs (each line is JSON):**
```json
{"level":"INFO","message":"Processing order request: orderId=ORD-12345","correlationId":"order-flow-demo"}
{"level":"INFO","message":"TRACE_ENTRY: method=checkInventory, args=[PROD-ABC, 5], description=Verify inventory availability","correlationId":"order-flow-demo"}
{"level":"DEBUG","message":"Checking inventory for productId=PROD-ABC, quantity=5","correlationId":"order-flow-demo"}
{"level":"INFO","message":"TRACE_EXIT: method=checkInventory, result=true, durationMs=0","correlationId":"order-flow-demo"}
{"level":"INFO","message":"TRACE_ENTRY: method=calculatePrice, args=[ORD-12345, 5, 29.99], description=Calculate order pricing with discounts","correlationId":"order-flow-demo"}
{"level":"DEBUG","message":"Calculating price for quantity=5, unitPrice=29.99","correlationId":"order-flow-demo"}
{"level":"INFO","message":"TRACE_EXIT: method=calculatePrice, result=149.95, durationMs=0","correlationId":"order-flow-demo"}
{"level":"INFO","message":"TRACE_ENTRY: method=processPayment, args=[ORD-12345, CREDIT_CARD, 149.95], description=Process payment for order","correlationId":"order-flow-demo"}
{"level":"DEBUG","message":"Processing payment method=CREDIT_CARD, amount=149.95","correlationId":"order-flow-demo"}
{"level":"INFO","message":"TRACE_EXIT: method=processPayment, result=PaymentResult{...}, durationMs=0","correlationId":"order-flow-demo"}
{"level":"INFO","message":"TRACE_ENTRY: method=processOrder, args=[ORD-12345, CUST-001], description=Process a customer order","correlationId":"order-flow-demo"}
{"level":"DEBUG","message":"Processing order ORD-12345 for customer CUST-001","correlationId":"order-flow-demo"}
{"level":"INFO","message":"TRACE_EXIT: method=processOrder, result=OrderResult{...}, durationMs=101","correlationId":"order-flow-demo"}
{"level":"INFO","message":"Order processing completed successfully: orderId=ORD-12345","correlationId":"order-flow-demo"}
```

---

### 5. AOP Exception Handling
```bash
curl -i http://localhost:8080/api/demo-aop-exception/INVALID_METHOD \
  -H "X-Correlation-ID: exception-demo"
```

**What happens:**
- Calls `businessService.processPayment()` with invalid payment method
- Method throws `RuntimeException`
- **TracingAspect catches and logs the exception:**
  - Method name
  - Exception message
  - Execution time
  - Full stack trace
  - **And the correlationId!**

**Console Log (Exception captured by AOP):**
```json
{"level":"INFO","message":"TRACE_ENTRY: method=processPayment, args=[ORDER-999, INVALID_METHOD, 99.99], description=Process payment for order","correlationId":"exception-demo"}
{"level":"DEBUG","message":"Processing payment method=INVALID_METHOD, amount=99.99","correlationId":"exception-demo"}
{"level":"ERROR","message":"TRACE_EXCEPTION: method=processPayment, exception=Payment method not supported, durationMs=1","correlationId":"exception-demo","exception":"java.lang.RuntimeException: Payment method not supported\n\tat com.example.logtracing.service.BusinessService.processPayment(BusinessService.java:...)\n..."}
{"level":"WARN","message":"Expected exception caught in controller: Payment method not supported","correlationId":"exception-demo"}
```

**Response:**
```json
{
  "error": "Payment method not supported",
  "hint": "Try with paymentMethod=INVALID_METHOD to see exception logging"
}
```

---

### 6. Concurrent Requests (Verify MDC Isolation)
```bash
# Terminal 1
curl -H "X-Correlation-ID: request-A" http://localhost:8080/api/trace &

# Terminal 2 (at the same time)
curl -H "X-Correlation-ID: request-B" http://localhost:8080/api/trace &
```

**What to observe in console:**
- All logs for request-A show `"correlationId":"request-A"`
- All logs for request-B show `"correlationId":"request-B"`
- They don't mix (no cross-contamination from servlet thread pool)
- This proves `MDC.remove()` in CorrelationIdFilter.finally is working!

---

## Key Log Patterns

### Filter Entry Point
```json
{"level":"DEBUG","message":"Received X-Correlation-ID header: request-123","correlationId":"request-123"}
```
or
```json
{"level":"DEBUG","message":"No X-Correlation-ID header found – generated new correlationId: uuid-...","correlationId":"uuid-..."}
```

### AOP Method Entry
```json
{"level":"INFO","message":"TRACE_ENTRY: method=checkInventory, args=[ProductID, 5], description=Verify inventory availability","correlationId":"..."}
```

### AOP Method Exit (Success)
```json
{"level":"INFO","message":"TRACE_EXIT: method=checkInventory, result=true, durationMs=2","correlationId":"..."}
```

### AOP Method Exit (Exception)
```json
{"level":"ERROR","message":"TRACE_EXCEPTION: method=processPayment, exception=Payment failed, durationMs=15","correlationId":"...","exception":"<stack trace>"}
```

### Business Logic
```json
{"level":"DEBUG","message":"Checking inventory for productId=PROD-XYZ, quantity=5","correlationId":"..."}
```

---

## Architecture & Integration Points

### Request Flow
```
HTTP Request
  ↓
CorrelationIdFilter
  ↓ (stores in MDC)
TraceController
  ↓
BusinessService (@Traced methods)
  ↓ (AOP intercepts each call)
TracingAspect logs entry/exit
  ↓
Optional: RestTemplate outbound call
  ↓ (interceptor reads MDC, adds header)
Response logged with correlationId
  ↓
MDC.remove() in finally
```

### Where correlationId Appears
1. ✅ Every log line (automatic via LogstashEncoder)
2. ✅ Response header: `X-Correlation-ID: <id>`
3. ✅ Outbound request header: `X-Correlation-ID: <id>` (automatic via RestTemplateInterceptor)
4. ✅ AOP entry/exit logs
5. ✅ Exception logs

---

## Common Issues & Fixes

| Issue | Solution |
|-------|----------|
| Logs aren't JSON | Check `logback-spring.xml` exists in `src/main/resources/` |
| correlationId missing from logs | Ensure `CorrelationIdFilter` is a `@Component` |
| TRACE_ENTRY/TRACE_EXIT not showing | Verify method has `@Traced` annotation and is `public` |
| AOP not intercepting | Check `TracingAspect` is a `@Component`, method is public |
| slow startup | Normal for Spring + AOP on first run (weaving takes time) |
| Port 8080 already in use | Edit `application.properties`: `server.port=8081` |

---

## Extending the Demo

### Add Another @Traced Method
```java
@Service
public class EmailService {
    @Traced(value = "sendEmail", description = "Send email notification")
    public void sendEmail(String to, String subject, String body) {
        // Code here - automatically logged by AOP
    }
}
```

### Add Custom MDC Fields (Beyond correlationId)
```java
MDC.put("userId", "user-123");
MDC.put("requestType", "ORDER");
// All logs now include these fields!
MDC.remove("userId");
MDC.remove("requestType");
```

### Ship Logs to ELK Stack
Replace the `JSON_CONSOLE` appender in `logback-spring.xml` with:
```xml
<appender name="JSON_FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
    <file>logs/application.log</file>
    <encoder class="net.logstash.logback.encoder.LogstashEncoder"/>
</appender>
```
Then use Filebeat to ship to Elasticsearch/Kibana.

---

## Resources

- 📖 [Spring AOP Documentation](https://docs.spring.io/spring-framework/reference/core/aop.html)
- 📖 [Logback Documentation](https://logback.qos.ch/)
- 📖 [logstash-logback-encoder](https://github.com/logstash/logstash-logback-encoder)
- 📖 [SLF4J MDC](https://www.slf4j.org/manual.html#mdc)
- 📖 [Spring Boot Logging](https://docs.spring.io/spring-boot/reference/features/logging.html)

