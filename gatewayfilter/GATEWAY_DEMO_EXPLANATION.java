/*
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║       SPRING CLOUD GATEWAY — COMPLETE DEMONSTRATION & EXPLANATION          ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * This file is a comprehensive reference document explaining all gateway concepts
 * demonstrated in this project. It is NOT meant to be compiled — it is a
 * learning/documentation file that walks through each concept with code snippets
 * and explanations.
 *
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │  TABLE OF CONTENTS                                                          │
 * ├─────────────────────────────────────────────────────────────────────────────┤
 * │  1. What is Spring Cloud Gateway?                                           │
 * │  2. Key Concepts: Routes, Predicates, Filters                               │
 * │  3. Route Configuration (YAML & Java)                                       │
 * │  4. PRE Filters — Request Manipulation                                      │
 * │  5. POST Filters — Response Manipulation                                    │
 * │  6. Global Filters                                                          │
 * │  7. Path Rewrites                                                           │
 * │  8. Custom Filter Factories                                                 │
 * │  9. Request Flow Diagram                                                    │
 * │  10. How to Run & Test                                                      │
 * └─────────────────────��───────────────────────────────────────────────────────┘
 */

// ═══════════════════════════════════════════════════════════════════════════════
// 1. WHAT IS SPRING CLOUD GATEWAY?
// ═══════════════════════════════════════════════════════════════════════════════
/*
 * Spring Cloud Gateway is a reactive API gateway built on Spring WebFlux.
 * It sits between clients and downstream microservices, providing:
 *
 *   • Routing        → Forward requests to appropriate backend services
 *   • Filtering      → Modify requests/responses as they pass through
 *   • Load Balancing → Distribute traffic across service instances
 *   • Security       → Rate limiting, authentication, etc.
 *
 * Architecture:
 *
 *   Client ──→ [Gateway :8080] ──→ [Service A :8081]
 *                    │
 *                    └──→ [Service B :8082]
 */


// ═══════════════════════════════════════════════════════════════════════════════
// 2. KEY CONCEPTS: ROUTES, PREDICATES, FILTERS
// ═══════════════════════════════════════════════════════════════════════════════
/*
 * ┌──────────────────────────────────────────────────────────────────────┐
 * │  ROUTE = Predicate + Filter(s) + URI                                │
 * │                                                                      │
 * │  • Predicate  → Condition that must match for route to activate     │
 * │                  (e.g., Path=/service/**, Header=X-Custom, Method)   │
 * │                                                                      │
 * │  • Filter     → Logic that modifies the request or response         │
 * │                  - PRE filters:  run BEFORE forwarding downstream    │
 * │                  - POST filters: run AFTER downstream responds       │
 * │                                                                      │
 * │  • URI        → The downstream target service URL                   │
 * └──────────────────────────────────────────────────────────────────────┘
 */


// ═══════════════════════════════════════════════════════════════════════════════
// 3. ROUTE CONFIGURATION (YAML & JAVA)
// ═══════════════════════════════════════════════════════════════════════════════

// ---------------------------------------------------------------------------
// 3A. YAML Configuration (declarative) — see gateway/src/main/resources/application.yml
// ---------------------------------------------------------------------------
/*
 * spring:
 *   cloud:
 *     gateway:
 *       routes:
 *         - id: rewrite-route                    ← Unique route identifier
 *           uri: http://localhost:8081            ← Downstream service
 *           predicates:
 *             - Path=/service/**                 ← Match all paths under /service/
 *           filters:
 *             - RewritePath=/service/(?<segment>.*), /api/${segment}   ← Path rewrite
 *             - AddRequestHeader=X-Rewrite-Applied, true              ← Inject header
 *
 * EXPLANATION:
 *   When a request hits GET http://localhost:8080/service/hello:
 *     1. Predicate matches: Path starts with /service/
 *     2. RewritePath filter transforms: /service/hello → /api/hello
 *     3. AddRequestHeader adds X-Rewrite-Applied:true to downstream request
 *     4. Forwards to http://localhost:8081/api/hello
 */

// ---------------------------------------------------------------------------
// 3B. Java Configuration (programmatic) — see gateway/.../config/GatewayConfig.java
// ---------------------------------------------------------------------------
/*
 * @Bean
 * public RouteLocator customRoutes(RouteLocatorBuilder builder) {
 *     return builder.routes()
 *         .route("java-config-route", r -> r
 *             .path("/java/**")                              // Predicate
 *             .filters(f -> f
 *                 .rewritePath("/java/(?<segment>.*)", "/api/${segment}") // Filter
 *                 .addRequestHeader("X-Route-Source", "java-config")     // Filter
 *                 .filter(customPreFilter.apply(config))                  // Custom filter
 *             )
 *             .uri("http://localhost:8081"))                  // Downstream URI
 *         .build();
 * }
 *
 * EXPLANATION:
 *   Java config gives full programmatic control. You can:
 *   - Inject custom filter beans
 *   - Use conditional logic to build routes dynamically
 *   - Mix with YAML routes (both are merged at runtime)
 */


// ═══════════════════════════════════════════════════════════════════════════════
// 4. PRE FILTERS — REQUEST MANIPULATION
// ═══════════════════════════════════════════════════════════════════════════════
/*
 * PRE filters execute BEFORE the request is forwarded to the downstream service.
 * They can modify: headers, query parameters, URI path, request body.
 *
 * ┌───���─────────────────────────────────────────────────────────────────────┐
 * │  BUILT-IN PRE FILTERS USED IN THIS PROJECT                             │
 * ├─────────────────────────────────────────────────────────────────────────┤
 * │  Filter                  │ What it does                                │
 * │──────────────────────────┼─────────────────────────────────────────────│
 * │  AddRequestHeader        │ Adds a new HTTP header to downstream req    │
 * │  SetRequestHeader        │ Overwrites an existing header                │
 * │  RemoveRequestHeader     │ Removes a header (e.g., Cookie)             │
 * │  AddRequestParameter     │ Appends a query parameter (?key=value)      │
 * │  RewritePath             │ Regex-based path transformation             │
 * │  SetPath                 │ Replaces the entire path                    │
 * │  StripPrefix             │ Removes N leading path segments             │
 * └─────────────────────────────────────────────────────────────────────────┘
 *
 * EXAMPLE — Adding a request header (YAML):
 *   filters:
 *     - AddRequestHeader=X-Custom-Request-Header, HelloFromGateway
 *
 * EXAMPLE — Removing a sensitive header:
 *   filters:
 *     - RemoveRequestHeader=Cookie           ← strips cookies before forwarding
 *
 * EXAMPLE — Adding query parameters:
 *   filters:
 *     - AddRequestParameter=source, gateway  ← appends ?source=gateway
 */

// ---------------------------------------------------------------------------
// 4A. CUSTOM PRE FILTER (RequestManipulationFilterFactory.java)
// ---------------------------------------------------------------------------
/*
 * Our custom PRE filter demonstrates how to write your own GatewayFilter:
 *
 * @Component
 * public class RequestManipulationFilterFactory
 *         extends AbstractGatewayFilterFactory<Config> {
 *
 *     @Override
 *     public GatewayFilter apply(Config config) {
 *         return (exchange, chain) -> {
 *             // ─── PRE PHASE: runs before forwarding ───
 *
 *             // 1. Generate a trace ID
 *             String traceId = UUID.randomUUID().toString();
 *
 *             // 2. Mutate the request (immutable in WebFlux, so we use .mutate())
 *             ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
 *                 .header("X-Client-Id", config.getClientId())   // inject header
 *                 .header("X-Trace-Id", traceId)                 // inject trace
 *                 .uri(newUriWithQueryParam)                      // add query param
 *                 .build();
 *
 *             // 3. Continue the filter chain with the mutated exchange
 *             return chain.filter(exchange.mutate().request(mutatedRequest).build());
 *         };
 *     }
 * }
 *
 * KEY POINTS:
 *   • Requests are IMMUTABLE in reactive Spring — use .mutate() to create a copy
 *   • Return chain.filter(mutatedExchange) to pass the modified request downstream
 *   • The filter factory pattern allows parameterization via Config class
 */


// ═══════════════════════════════════════════════════════════════════════════════
// 5. POST FILTERS — RESPONSE MANIPULATION
// ═══════════════════════════════════════════════════════════════════════════════
/*
 * POST filters execute AFTER the downstream service responds but BEFORE
 * the response is sent back to the client.
 *
 * ┌─────────────────────────────────────────────────────────────────────────┐
 * │  BUILT-IN POST FILTERS USED IN THIS PROJECT                            │
 * ├─────────────────────────────────────────────────────────────────────────┤
 * │  Filter                  │ What it does                                │
 * │──────────────────────────┼─────────────────────────────────────────────│
 * │  AddResponseHeader       │ Adds a header to the client response        │
 * └─────────────────────────────────────────────────────────────────────────┘
 *
 * EXAMPLE — Adding response headers (YAML):
 *   filters:
 *     - AddResponseHeader=X-Custom-Response-Header, ProcessedByGateway
 *     - AddResponseHeader=X-Response-Timestamp, "{datetime}"
 *
 * The client will see these headers in the HTTP response.
 */

// ---------------------------------------------------------------------------
// 5A. CUSTOM POST FILTER (ResponseManipulationFilterFactory.java)
// ---------------------------------------------------------------------------
/*
 * POST logic is achieved by using .then() on the Mono returned by chain.filter():
 *
 * @Override
 * public GatewayFilter apply(Config config) {
 *     return (exchange, chain) -> {
 *
 *         // chain.filter() forwards request downstream and returns Mono<Void>
 *         return chain.filter(exchange).then(Mono.fromRunnable(() -> {
 *
 *             // ─── POST PHASE: runs after downstream responds ───
 *             ServerHttpResponse response = exchange.getResponse();
 *
 *             response.getHeaders().add("X-Processed-By", "api-gateway");
 *             response.getHeaders().add("X-Response-Time", ZonedDateTime.now().toString());
 *             response.getHeaders().add("X-Service-Name", config.getServiceName());
 *         }));
 *     };
 * }
 *
 * KEY POINTS:
 *   • chain.filter(exchange) is the "forwarding" call
 *   • .then(Mono.fromRunnable(...)) hooks into the POST phase
 *   • At this point, response headers can still be modified
 *   • Response body modification is more complex (requires DataBuffer decoration)
 */


// ═══════════════════════════════════════════════════════════════════════════════
// 6. GLOBAL FILTERS
// ═══════════════════════════════════════════════════════════════════════════════
/*
 * Global filters apply to ALL routes automatically (no per-route wiring needed).
 * They implement GlobalFilter + Ordered interfaces.
 *
 * Our LoggingGlobalFilter (LoggingGlobalFilter.java):
 *
 * @Component
 * public class LoggingGlobalFilter implements GlobalFilter, Ordered {
 *
 *     @Override
 *     public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
 *
 *         // ─── PRE: before forwarding ───
 *         log.info("[PRE] {} {}", request.getMethod(), request.getURI());
 *         exchange.getAttributes().put("requestStartTime", System.currentTimeMillis());
 *
 *         return chain.filter(exchange).then(Mono.fromRunnable(() -> {
 *             // ─── POST: after response ───
 *             long elapsed = System.currentTimeMillis() - startTime;
 *             log.info("[POST] status={}, elapsed={}ms", response.getStatusCode(), elapsed);
 *         }));
 *     }
 *
 *     @Override
 *     public int getOrder() { return -1; }  // lower = runs first
 * }
 *
 * KEY POINTS:
 *   • Implements BOTH pre and post in a single filter using .then()
 *   • getOrder() controls execution priority (-1 = very early)
 *   • Perfect for cross-cutting concerns: logging, metrics, auth checks
 *   • No configuration needed per route — auto-applied to everything
 *
 * FILTER EXECUTION ORDER:
 *   Pre Phase:   GlobalFilter(order=-1) → built-in filters → route-specific filters
 *   Post Phase:  route-specific filters → built-in filters → GlobalFilter (reverse)
 */


// ═══════════════════════════════════════════════════════════════════════════════
// 7. PATH REWRITES
// ═══════════════════════════════════════════════════════════════════════════════
/*
 * Spring Cloud Gateway provides multiple strategies for path manipulation:
 *
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │  Strategy       │ YAML Example                         │ Result             │
 * │─────────────────┼──────────────────────────────────────┼────────────────────│
 * │  RewritePath    │ RewritePath=/service/(?<s>.*), /api/${s}                  │
 * │                 │ /service/hello → /api/hello           │ Regex-based        │
 * │─────────────────┼──────────────────────────────────────┼────────────────────│
 * │  SetPath        │ SetPath=/api/hello                    │ Fixed replacement  │
 * │                 │ /fixed → /api/hello                   │ Absolute           │
 * │─────────────────┼──────────────────────────────────────┼────────────────────│
 * │  StripPrefix    │ StripPrefix=1                         │ Remove N segments  │
 * │                 │ /v1/api/hello → /api/hello            │ Leading strip      │
 * │─────────────────┼─��────────────────────────────────────┼────────────────────│
 * │  PrefixPath     │ PrefixPath=/api                       │ Prepend segments   │
 * │                 │ /hello → /api/hello                   │ Prefix             │
 * └─────────────────────────────────────────────────────────────────────────────┘
 *
 * DEMONSTRATED IN THIS PROJECT:
 *
 *   Route: rewrite-route
 *     Client:     GET http://localhost:8080/service/hello
 *     Downstream: GET http://localhost:8081/api/hello
 *     Filter:     RewritePath=/service/(?<segment>.*), /api/${segment}
 *
 *   Route: set-path-route
 *     Client:     GET http://localhost:8080/fixed
 *     Downstream: GET http://localhost:8081/api/hello
 *     Filter:     SetPath=/api/hello
 *
 *   Route: strip-prefix-route
 *     Client:     GET http://localhost:8080/v1/api/hello
 *     Downstream: GET http://localhost:8081/api/hello
 *     Filter:     StripPrefix=1  (removes "/v1")
 */


// ═══════════════════════════════════════════════════════════════════════════════
// 8. CUSTOM FILTER FACTORIES
// ═══════════════════════════════════════════════════════════════════════════════
/*
 * To create reusable, configurable filters, extend AbstractGatewayFilterFactory:
 *
 *   @Component
 *   public class MyFilterFactory extends AbstractGatewayFilterFactory<MyFilterFactory.Config> {
 *
 *       public MyFilterFactory() {
 *           super(Config.class);    // Config class for parameterization
 *       }
 *
 *       @Override
 *       public GatewayFilter apply(Config config) {
 *           return (exchange, chain) -> {
 *               // Your filter logic here
 *               return chain.filter(exchange);
 *           };
 *       }
 *
 *       public static class Config {
 *           private String myParam;
 *           // getters/setters
 *       }
 *   }
 *
 * NAMING CONVENTION:
 *   Class name "XxxGatewayFilterFactory" → use "Xxx" in YAML
 *   Class name "RequestManipulationFilterFactory" → use "RequestManipulation" in YAML
 *
 * USAGE IN YAML:
 *   filters:
 *     - name: RequestManipulation
 *       args:
 *         clientId: my-client
 *
 * USAGE IN JAVA CONFIG:
 *   .filter(requestManipulationFilterFactory.apply(config))
 */


// ═══════════════════════════════════════════════════════════════════════════════
// 9. REQUEST FLOW DIAGRAM
// ══════════════════════════════════���════════════════════════════════════════════
/*
 *  Client Request: GET http://localhost:8080/java/hello
 *         │
 *         ▼
 *  ┌──────────────────────────────────────────────────────────────────────┐
 *  │                    SPRING CLOUD GATEWAY (:8080)                       │
 *  │                                                                      │
 *  │  Step 1: ROUTE MATCHING                                              │
 *  │    Route "java-config-route" matches predicate Path=/java/**         │
 *  │                                                                      │
 *  │  Step 2: PRE FILTER CHAIN (executes top → bottom)                    │
 *  │    ┌─────────────────────────────────────────────────────────────┐   │
 *  │    │ ① LoggingGlobalFilter [PRE]                                 │   │
 *  │    │    → Logs: "[PRE] GET /java/hello"                          │   │
 *  │    │    → Stores startTime in exchange attributes                │   │
 *  │    │                                                             │   │
 *  │    │ ② RewritePath filter                                        │   │
 *  │    │    → /java/hello → /api/hello                               │   │
 *  │    │                                                             │   │
 *  │    │ ③ AddRequestHeader filter                                   │   │
 *  │    │    → Adds: X-Route-Source: java-config                      │   │
 *  │    │                                                             │   │
 *  │    │ ④ AddRequestParameter filter                                │   │
 *  │    │    → Appends: ?routed-by=java                               │   │
 *  │    │                                                             │   │
 *  │    │ ⑤ RequestManipulationFilter [Custom PRE]                    │   │
 *  │    │    → Adds: X-Client-Id: java-config-client                  │   ���
 *  │    │    → Adds: X-Trace-Id: <uuid>                               │   │
 *  │    │    → Appends: &traceparent=<uuid>                           │   │
 *  │    └──────────────────────────────────────────────────────────���──┘   │
 *  │                                                                      │
 *  │  Step 3: FORWARD TO DOWNSTREAM                                       │
 *  │    → GET http://localhost:8081/api/hello?routed-by=java&traceparent=…│
 *  │    → With headers: X-Route-Source, X-Client-Id, X-Trace-Id          │
 *  │                                                                      │
 *  │  Step 4: DOWNSTREAM RESPONDS (200 OK + JSON body)                    │
 *  │                                                                      │
 *  │  Step 5: POST FILTER CHAIN (executes bottom → top)                   │
 *  │    ┌─────────────────────────────────────────────────────────────┐   │
 *  │    │ ⑥ ResponseManipulationFilter [Custom POST]                  │   │
 *  │    │    → Adds response header: X-Processed-By: api-gateway      │   │
 *  │    │    → Adds response header: X-Response-Time: <timestamp>     │   │
 *  │    │    → Adds response header: X-Service-Name: mock-service     │   │
 *  │    │                                                             │   │
 *  │    │ ⑦ AddResponseHeader filter                                  │   │
 *  │    │    → Adds response header: X-Java-Route: true               │   │
 *  │    │                                                             │   │
 *  │    │ ⑧ LoggingGlobalFilter [POST]                                │   │
 *  │    │    → Logs: "[POST] status=200, elapsed=45ms"                │   │
 *  │    └─────────────────────────────────────────────────────────────┘   │
 *  └──────────────────────────────────────────────────────────────────────┘
 *         │
 *         ▼
 *  Client Response:
 *    Status: 200 OK
 *    Headers: X-Processed-By, X-Response-Time, X-Service-Name, X-Java-Route
 *    Body: {"message":"Hello from mock-service!", "req-header-x-client-id":"...", ...}
 */


// ═══════════════════════════════════════════════════════════════════════════════
// 10. HOW TO RUN & TEST
// ═══════════════════════════════════════════════════════════════════════════════
/*
 * PREREQUISITES:
 *   • Java 17+ (this project uses Java 21)
 *   • Maven 3.8+
 *
 * BUILD:
 *   mvn clean package -DskipTests
 *
 * RUN (two terminals):
 *   Terminal 1:  cd mock-service && mvn spring-boot:run    (starts on port 8081)
 *   Terminal 2:  cd gateway && mvn spring-boot:run         (starts on port 8080)
 *
 * TEST EACH CONCEPT:
 *
 *   ┌──────────────────────────────────────────────────────────────────────────┐
 *   │ # PATH REWRITE demo                                                     │
 *   │ curl http://localhost:8080/service/hello                                 │
 *   │ → Rewrites /service/hello to /api/hello                                 │
 *   │ → Check response body: "path":"/api/hello"                              │
 *   │                                                                         │
 *   │ # REQUEST HEADER MANIPULATION demo                                      │
 *   │ curl http://localhost:8080/headers/headers                               │
 *   │ → Response body shows all headers received by downstream                │
 *   │ → Verify: "x-custom-request-header":"HelloFromGateway"                  │
 *   │                                                                         │
 *   │ # QUERY PARAMETER INJECTION demo                                        │
 *   │ curl http://localhost:8080/query/hello                                   │
 *   │ → Check response body: "req-param-source":"gateway"                     │
 *   │ → Check response body: "req-param-version":"v3"                         │
 *   │                                                                         │
 *   │ # RESPONSE HEADER MANIPULATION demo                                     │
 *   │ curl -v http://localhost:8080/headers/hello                              │
 *   │ → Check response HEADERS (not body):                                    │
 *   │   X-Custom-Response-Header: ProcessedByGateway                          │
 *   │                                                                         │
 *   │ # FULL PIPELINE (custom PRE + POST filters)                             │
 *   │ curl -v http://localhost:8080/java/hello                                 │
 *   │ → Request headers injected: X-Client-Id, X-Trace-Id                     │
 *   │ → Query param injected: traceparent                                     │
 *   │ → Response headers added: X-Processed-By, X-Response-Time              │
 *   │                                                                         │
 *   │ # HEADER REMOVAL demo                                                   │
 *   │ curl -v -X POST http://localhost:8080/echo/echo                         │
 *   │   -H "Cookie: secret=abc" -H "Content-Type: application/json"          │
 *   │   -d '{"test":true}'                                                    │
 *   │ → Cookie header is STRIPPED before reaching downstream                  │
 *   │ → Response body shows NO "cookie" in receivedHeaders                    │
 *   │                                                                         │
 *   │ # STRIP PREFIX demo                                                     │
 *   │ curl http://localhost:8080/v1/api/hello                                  │
 *   │ → StripPrefix=1 removes "/v1", forwarding /api/hello                    │
 *   │                                                                         │
 *   │ # INSPECT ALL ROUTES                                                    │
 *   │ curl http://localhost:8080/actuator/gateway/routes                       │
 *   └──────────────────────────────────────────────────────────────────────────┘
 *
 * OBSERVE GATEWAY LOGS:
 *   When you make any request, the gateway console will show:
 *
 *   INFO  [PRE]  GET http://localhost:8080/service/hello | headers: {...}
 *   INFO  [POST] GET http://localhost:8080/service/hello | status: 200 | elapsed: 32 ms
 *
 *   These are produced by the LoggingGlobalFilter (runs on every route).
 */


// ═══════════════════════════════════════════════════════════════════════════════
// SUMMARY TABLE OF ALL FILTERS IN THIS PROJECT
// ═══════════════════════════════════════════════════════════════════════════════
/*
 * ┌───────────────────────────────────────────────────────────────────────────────────┐
 * │  Filter Name                     │ Type        │ Phase │ Scope    │ Purpose       │
 * │──────────────────────────────────┼─────────────┼───────┼──────────┼───────────────│
 * │  LoggingGlobalFilter             │ GlobalFilter│ Both  │ All      │ Log & timing  │
 * │  AddRequestHeader                │ Built-in    │ PRE   │ Per-route│ Inject header │
 * │  SetRequestHeader                │ Built-in    │ PRE   │ Per-route│ Override hdr  │
 * │  RemoveRequestHeader             │ Built-in    │ PRE   │ Per-route│ Strip header  │
 * │  AddRequestParameter             │ Built-in    │ PRE   │ Per-route│ Add param     │
 * │  RewritePath                     │ Built-in    │ PRE   │ Per-route│ Regex rewrite │
 * │  SetPath                         │ Built-in    │ PRE   │ Per-route│ Fixed path    │
 * │  StripPrefix                     │ Built-in    │ PRE   │ Per-route│ Remove prefix │
 * │  AddResponseHeader               │ Built-in    ��� POST  │ Per-route│ Inject resp hdr│
 * │  RequestManipulationFilterFactory│ Custom      │ PRE   │ Per-route│ Full req edit │
 * │  ResponseManipulationFilterFactory│ Custom     │ POST  │ Per-route│ Full resp edit│
 * └───────────────────────────────────────────────────────────────────────────────────┘
 */

