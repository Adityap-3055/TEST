# Spring Cloud Gateway — Filter & Route Demo

## Project Structure

```
gatewayfilter/
├── pom.xml                          ← parent POM (multi-module)
├── mock-service/                    ← downstream Spring Boot web app (port 8081)
│   └── src/.../MockController.java  ← /api/hello, /api/headers, /api/echo
└── gateway/                         ← Spring Cloud Gateway (port 8080)
    ├── application.yml              ← YAML route definitions (5 routes)
    └── src/main/java/com/demo/gateway/
        ├── GatewayApplication.java
        ├── config/
        │   └── GatewayConfig.java                      ← Java-config routes (2 routes)
        └── filters/
            ├── LoggingGlobalFilter.java                ← Global PRE+POST (all routes)
            ├── RequestManipulationFilterFactory.java   ← Custom PRE GatewayFilter
            └── ResponseManipulationFilterFactory.java  ← Custom POST GatewayFilter
```

---

## Build & Run

```bash
# From workspace root — build both modules
mvn clean package -DskipTests

# Terminal 1 — start downstream mock service (must be first)
cd mock-service
mvn spring-boot:run

# Terminal 2 — start gateway
cd gateway
mvn spring-boot:run
```

---

## Routes Reference

| Route ID            | Gateway URL                          | Downstream URL              | Key Filters |
|---------------------|--------------------------------------|-----------------------------|-------------|
| `rewrite-route`     | `GET /service/hello`                 | `/api/hello`                | `RewritePath`, `AddRequestHeader` |
| `add-header-route`  | `GET /headers/hello`                 | `/api/hello`                | `AddRequestHeader` (×2), `AddResponseHeader` (×2) |
| `query-param-route` | `GET /query/hello`                   | `/api/hello?source=gateway&version=v3` | `AddRequestParameter` |
| `set-path-route`    | `GET /fixed`                         | `/api/hello`                | `SetPath` |
| `echo-route`        | `POST /echo/echo`                    | `/api/echo`                 | `RemoveRequestHeader`, `SetRequestHeader` |
| `java-config-route` | `GET /java/hello`                    | `/api/hello`                | Custom PRE + POST filters |
| `strip-prefix-route`| `GET /v1/api/hello`                  | `/api/hello`                | `StripPrefix` |

---

## Test Commands (curl)

```bash
# 1. PATH REWRITE — /service/** → /api/**
curl -v http://localhost:8080/service/hello

# 2. REQUEST HEADER INJECTION — see X-Custom-Request-Header in response body
curl -v http://localhost:8080/headers/headers

# 3. QUERY PARAM INJECTION — see req-param-source and req-param-version in response
curl -v http://localhost:8080/query/hello

# 4. SET PATH — always hits /api/hello
curl -v http://localhost:8080/fixed

# 5. POST ECHO + header removal/override
curl -v -X POST http://localhost:8080/echo/echo \
  -H "Content-Type: application/json" \
  -H "Cookie: secret=abc" \
  -d '{"test":true}'

# 6. JAVA CONFIG ROUTE — uses custom PRE + POST filter factories
curl -v http://localhost:8080/java/hello

# 7. STRIP PREFIX — /v1/api/hello → /api/hello
curl -v http://localhost:8080/v1/api/hello

# Inspect all registered routes via Actuator
curl http://localhost:8080/actuator/gateway/routes | python -m json.tool
```

---

## Concept Map

```
Incoming Request
      │
      ▼
┌─────────────────────────────────────────────┐
│           Spring Cloud Gateway              │
│                                             │
│  1. Route Matching (predicates)             │
│     ↓                                       │
│  2. PRE Filters (ordered chain)             │
│     ├─ LoggingGlobalFilter (global, -1)     │
│     ├─ Built-in: RewritePath / SetPath      │   ← Path Rewrite
│     ├─ Built-in: AddRequestHeader           │   ← Request Manipulation
│     ├─ Built-in: AddRequestParameter        │   ← Request Manipulation
│     ├─ Built-in: RemoveRequestHeader        │   ← Request Manipulation
│     └─ Custom:  RequestManipulationFilter   │   ← Custom PRE filter
│     ↓                                       │
│  3. Forward to Downstream (mock-service)    │
│     ↓                                       │
│  4. POST Filters (reverse order)            │
│     ├─ Custom:  ResponseManipulationFilter  │   ← Custom POST filter
│     ├─ Built-in: AddResponseHeader          │   ← Response Manipulation
│     └─ LoggingGlobalFilter (logs elapsed)   │
└─────────────────────────────────────────────┘
      │
      ▼
 Client Response
```

