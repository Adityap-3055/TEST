# 📚 Log Tracing Microservice Demo — Documentation Index

Welcome! This is a **production-ready Spring Boot microservice** demonstrating structured JSON logging, correlation IDs, and AOP-based method tracing.

---

## 📖 Documentation Files (Start Here!)

### 🚀 Quick Start (5 minutes)
- **File:** `QUICK_REFERENCE.md`
- **Contains:** Copy-paste commands, test endpoints, common fixes
- **When:** You want to run tests quickly
- **Read first if:** You just want to see it working

### 📋 Step-by-Step Demo (15 minutes)
- **File:** `DEMO.md`
- **Contains:** 9 detailed steps with expected output
- **When:** You want to understand each feature
- **Read second after:** Getting curious about how things work

### 📖 Complete Architecture (30 minutes)
- **File:** `README.md`
- **Contains:** Project structure, how it works, example logs, file-by-file breakdown
- **When:** You want deep understanding
- **Read third when:** You're ready for architectural details

### 🎯 Project Summary (5 minutes)
- **File:** `PROJECT_SUMMARY.md`
- **Contains:** What was built, key components, production checklist
- **When:** You want a bird's eye view
- **Read if:** You need a quick reference card

---

## 🔧 Source Code Overview

### Entry Point
```
src/main/java/com/example/logtracing/LogTracingApplication.java
```
Spring Boot `@SpringBootApplication` — the starting point.

### Core Components

#### 1. Correlation ID Handling
```
src/main/java/com/example/logtracing/filter/CorrelationIdFilter.java
```
Servlet filter that:
- Reads `X-Correlation-ID` header from incoming requests
- Generates UUID if missing
- Stores in MDC for automatic propagation
- Clears MDC after request (prevents thread leakage)

#### 2. AOP Method Tracing
```
src/main/java/com/example/logtracing/aspect/Traced.java           (annotation)
src/main/java/com/example/logtracing/aspect/TracingAspect.java    (advice)
```
Aspect-Oriented Programming for automatic logging:
- `@Traced` annotation marks methods for interception
- `TracingAspect` logs method entry, exit, timing, and exceptions
- No code cluttering — clean separation of concerns

#### 3. Service Layer
```
src/main/java/com/example/logtracing/service/BusinessService.java
```
Examples of `@Traced` methods:
- `checkInventory()`
- `calculatePrice()`
- `processPayment()`
- `processOrder()`

Each method gets automatic AOP tracing (entry/exit/exception logging).

#### 4. HTTP Integration
```
src/main/java/com/example/logtracing/config/RestTemplateConfig.java     (outbound)
src/main/java/com/example/logtracing/controller/TraceController.java     (endpoints)
```
- RestTemplate interceptor propagates correlation ID on outbound calls
- REST controller endpoints for testing

### Configuration

```
src/main/resources/logback-spring.xml
```
Logstash Logback Encoder configuration:
- Every log line is a JSON object
- Automatically includes MDC fields (correlation ID)
- Machine-readable for log aggregators

```
src/main/resources/application.properties
```
Spring Boot configuration:
- Application name
- Server port
- Logging levels

### Build
```
pom.xml
```
Maven configuration:
- Spring Boot 3.2.5
- Spring AOP
- AspectJ runtime
- Logstash encoder

---

## 🚀 Quick Start Commands

### Run via batch script (Windows)
```bash
.\run.bat run      # Start the app
.\run.bat build    # Just compile
.\run.bat jar      # Build standalone JAR
.\run.bat clean    # Clean build folder
```

### Run via Maven
```bash
# Build
mvn clean compile

# Run
mvn spring-boot:run

# Package
mvn clean package -DskipTests
```

### Test the app (in another terminal)
```bash
# Auto-generated correlation ID
curl http://localhost:8080/api/health

# Custom correlation ID
curl -H "X-Correlation-ID: my-trace" http://localhost:8080/api/health

# Full AOP demo (process order with multiple @Traced calls)
curl -X POST http://localhost:8080/api/process-order \
  -H "Content-Type: application/json" \
  -H "X-Correlation-ID: order-001" \
  -d '{"orderId":"O1","customerId":"C1","productId":"P1","quantity":5,"unitPrice":10}'
```

See **QUICK_REFERENCE.md** for many more examples!

---

## 🎓 Learning Path

### For Beginners
1. Read **QUICK_REFERENCE.md** — see it working first
2. Run the commands → observe the JSON logs
3. Read **DEMO.md** — step-by-step walkthrough
4. Try modifying code → restart → see changes

### For Intermediate Developers
1. Read **README.md** → understand the architecture
2. Examine **CorrelationIdFilter.java** → learn Servlet filters
3. Examine **TracingAspect.java** → learn AOP
4. Run the tests → understand the flow

### For Advanced Developers
1. Extend with more `@Traced` methods
2. Add custom MDC fields
3. Integrate with distributed tracing (Jaeger, Zipkin)
4. Ship logs to ELK / Splunk / Datadog
5. Implement trace sampling

---

## 📊 Feature Matrix

| Feature | Implemented | File | Example |
|---------|-------------|------|---------|
| Structured JSON logging | ✅ | logback-spring.xml | Every log is `{"timestamp":"...","level":"...","correlationId":"..."}` |
| Correlation ID generation | ✅ | CorrelationIdFilter.java | Auto-generates UUID if header missing |
| Correlation ID propagation | ✅ | CorrelationIdFilter.java | Reuses header if present |
| MDC integration | ✅ | CorrelationIdFilter.java | `MDC.put()` / `MDC.remove()` |
| Outbound header injection | ✅ | RestTemplateConfig.java | Interceptor adds `X-Correlation-ID` |
| AOP method entry logging | ✅ | TracingAspect.java | `TRACE_ENTRY: method=..., args=...` |
| AOP method exit logging | ✅ | TracingAspect.java | `TRACE_EXIT: method=..., result=..., durationMs=...` |
| AOP exception logging | ✅ | TracingAspect.java | `TRACE_EXCEPTION: method=..., exception=..., stack_trace=...` |
| Thread-safe cleanup | ✅ | CorrelationIdFilter.java | finally block with MDC.remove() |
| Custom annotation | ✅ | Traced.java | `@Traced(value="name", description="...")` |
| Multi-step workflows | ✅ | TraceController.java | `/api/process-order` calls multiple @Traced methods |

---

## 🏗️ Project Structure

```
logTracing/
│
├── 📄 Documentation (START HERE!)
│   ├── README.md                 ← Architecture & deep dive
│   ├── DEMO.md                   ← 9-step walkthrough
│   ├── QUICK_REFERENCE.md        ← Copy-paste commands
│   ├── PROJECT_SUMMARY.md        ← Quick overview
│   └── INDEX.md                  ← This file
│
├── 🔧 Source Code
│   └── src/main/java/com/example/logtracing/
│       ├── LogTracingApplication.java
│       ├── filter/
│       │   └── CorrelationIdFilter.java
│       ├── config/
│       │   └── RestTemplateConfig.java
│       ├── aspect/
│       │   ├── Traced.java
│       │   └── TracingAspect.java
│       ├── service/
│       │   └── BusinessService.java
│       └── controller/
│           └── TraceController.java
│
├── ⚙️ Configuration
│   └── src/main/resources/
│       ├── logback-spring.xml
│       └── application.properties
│
├── 🏗️ Build
│   ├── pom.xml
│   ├── run.bat                   ← Quick-start Windows batch
│   └── target/                   ← Build output
│       └── log-tracing-0.0.1-SNAPSHOT.jar
│
└── 📦 Dependencies
    └── Declared in pom.xml:
        - Spring Boot 3.2.5
        - Spring AOP
        - AspectJ
        - Logstash Logback Encoder
```

---

## 🎯 Key Concepts Demonstrated

### 1. MDC (Mapped Diagnostic Context)
- Store correlation ID once → appears on every log line
- Thread-local storage → safe in servlet containers
- Auto-included by LogstashEncoder → no manual extraction

### 2. AOP (Aspect-Oriented Programming)
- Separate tracing concerns from business code
- `@Around` advice wraps method execution
- Intercept, log, execute, handle exceptions — all automatic

### 3. Structured Logging
- JSON format → machine-readable
- Consistent fields → parseable by tools
- Include context → easy debugging

### 4. Servlet Filter
- Intercept all HTTP requests
- Generate/extract correlation ID
- Store in MDC for scope of request
- Clean up to prevent leakage

### 5. HTTP Interceptor
- Intercept outbound HTTP calls
- Read MDC → inject header
- Downstream services receive same trace ID

---

## 🧪 Test Scenarios

### Scenario 1: Basic Health Check
```bash
curl http://localhost:8080/api/health
```
**Tests:** Auto-generated correlation ID, single JSON log line

### Scenario 2: Custom Correlation ID
```bash
curl -H "X-Correlation-ID: my-trace" http://localhost:8080/api/health
```
**Tests:** Header reuse, echo in response

### Scenario 3: Multi-Step Workflow with AOP
```bash
curl -X POST http://localhost:8080/api/process-order \
  -H "X-Correlation-ID: order-flow" \
  -d '{"orderId":"O1",...}'
```
**Tests:** Multiple @Traced methods, AOP entry/exit logging, timing

### Scenario 4: Exception Handling
```bash
curl http://localhost:8080/api/demo-aop-exception/INVALID
```
**Tests:** Exception in @Traced method, AOP exception logging

### Scenario 5: Concurrency
```bash
# Two concurrent requests
curl -H "X-Correlation-ID: A" http://localhost:8080/api/trace &
curl -H "X-Correlation-ID: B" http://localhost:8080/api/trace &
```
**Tests:** MDC isolation between threads, no cross-contamination

---

## ✅ What You'll Learn

- ✅ How to implement correlation IDs in microservices
- ✅ MDC for automatic context propagation
- ✅ Structured JSON logging with Logback
- ✅ Spring AOP for cross-cutting concerns
- ✅ Servlet filters & HTTP interceptors
- ✅ Production-ready patterns
- ✅ How to trace requests across services
- ✅ Clean architecture (separation of concerns)

---

## 🔗 Recommended Reading Order

1. **This file** (INDEX.md) — 5 min orientation
2. **QUICK_REFERENCE.md** — Run it! See it work!
3. **DEMO.md** — Understand each step
4. **README.md** — Deep architectural dive
5. **Source code** — Read with understanding

---

## 🚀 Next Steps

### To Get It Running
```bash
cd C:\Users\B15962\ProgPractice\logTracing
mvn clean compile
mvn spring-boot:run
```

Then open **QUICK_REFERENCE.md** for test commands.

### To Extend It
- Add more `@Traced` methods
- Add custom MDC fields (`userId`, `request type`, etc.)
- Integrate Jaeger for distributed tracing
- Ship logs to ELK/Splunk

### To Deploy It
```bash
mvn clean package -DskipTests
java -jar target/log-tracing-0.0.1-SNAPSHOT.jar
```

---

## 📞 Troubleshooting

| Issue | Solution |
|-------|----------|
| Logs aren't JSON | Check `logback-spring.xml` exists |
| Port 8080 in use | Edit `application.properties` → `server.port=8081` |
| `correlationId` not in logs | Verify `CorrelationIdFilter` is `@Component` |
| AOP not working | Confirm method is `public` and has `@Traced` |
| Slow startup | Normal — AOP weaving takes time on first run |

Full troubleshooting in **README.md**.

---

## 📚 Resources

- [Spring AOP Docs](https://docs.spring.io/spring-framework/reference/core/aop.html)
- [Logback Docs](https://logback.qos.ch/)
- [SLF4J MDC](https://www.slf4j.org/manual.html#mdc)
- [logstash-logback-encoder](https://github.com/logstash/logstash-logback-encoder)
- [Spring Boot Logging](https://docs.spring.io/spring-boot/reference/features/logging.html)

---

## ✨ Summary

You have a **complete, runnable example** of how to build microservices with:
- 🎯 Correlation IDs for distributed tracing
- 📊 Structured JSON logging
- 🔌 Automatic context propagation (MDC)
- ⚡ Clean code via AOP
- 🚀 Production-ready patterns

**Status:** ✅ Ready to run, test, learn, and extend!

---

**Start here:** Run QUICK_REFERENCE.md commands → Read DEMO.md → Explore README.md

Enjoy! 🚀

