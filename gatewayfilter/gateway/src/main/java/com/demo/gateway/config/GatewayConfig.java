package com.demo.gateway.config;

import com.demo.gateway.filters.RequestManipulationFilterFactory;
import com.demo.gateway.filters.ResponseManipulationFilterFactory;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JAVA-BASED ROUTE CONFIGURATION
 * ────────────────────────────────
 * Complements application.yml routes with programmatic route definitions.
 * Demonstrates using custom GatewayFilter factories inside RouteLocatorBuilder.
 */
@Configuration
public class GatewayConfig {

    private final RequestManipulationFilterFactory requestManipulationFilterFactory;
    private final ResponseManipulationFilterFactory responseManipulationFilterFactory;

    public GatewayConfig(RequestManipulationFilterFactory requestManipulationFilterFactory,
                         ResponseManipulationFilterFactory responseManipulationFilterFactory) {
        this.requestManipulationFilterFactory = requestManipulationFilterFactory;
        this.responseManipulationFilterFactory = responseManipulationFilterFactory;
    }

    @Bean
    public RouteLocator customRoutes(RouteLocatorBuilder builder) {

        // Config objects for custom filters
        RequestManipulationFilterFactory.Config reqConfig = new RequestManipulationFilterFactory.Config();
        reqConfig.setClientId("java-config-client");

        ResponseManipulationFilterFactory.Config resConfig = new ResponseManipulationFilterFactory.Config();
        resConfig.setServiceName("mock-service");

        return builder.routes()

                // ── Route A: FULL PIPELINE DEMO (Java config) ──────────────────
                // Incoming:  GET http://localhost:8080/java/hello
                // Applies:   path rewrite + custom request manipulation (PRE)
                //            + custom response manipulation (POST)
                .route("java-config-route", r -> r
                        .path("/java/**")
                        .filters(f -> f
                                // Path rewrite: /java/hello → /api/hello
                                .rewritePath("/java/(?<segment>.*)", "/api/${segment}")

                                // Built-in PRE: inject headers & params
                                .addRequestHeader("X-Route-Source", "java-config")
                                .addRequestParameter("routed-by", "java")

                                // Custom PRE filter: adds X-Client-Id + X-Trace-Id + traceparent param
                                .filter(requestManipulationFilterFactory.apply(reqConfig))

                                // Built-in POST: add response header
                                .addResponseHeader("X-Java-Route", "true")

                                // Custom POST filter: adds X-Processed-By, X-Response-Time, X-Service-Name
                                .filter(responseManipulationFilterFactory.apply(resConfig))
                        )
                        .uri("http://localhost:8081"))

                // ── Route B: STRIP PREFIX DEMO ─────────────────────────────────
                // Incoming:  GET http://localhost:8080/v1/api/hello
                // StripPrefix=1 removes the first path segment (/v1),
                // result forwarded to http://localhost:8081/api/hello
                .route("strip-prefix-route", r -> r
                        .path("/v1/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .addRequestHeader("X-API-Version", "v1")
                                .addResponseHeader("X-Upstream-Version", "v1")
                        )
                        .uri("http://localhost:8081"))

                .build();
    }
}

