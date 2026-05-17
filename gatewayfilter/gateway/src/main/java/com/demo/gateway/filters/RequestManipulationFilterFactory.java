package com.demo.gateway.filters;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * REQUEST MANIPULATION GATEWAY FILTER FACTORY
 * ─────────────────────────────────────────────
 * Named "RequestManipulation" so it can be referenced in YAML as:
 *   filters:
 *     - RequestManipulation=<clientId>
 *
 * PRE phase actions:
 *  1. Injects X-Client-Id header using the configured value.
 *  2. Appends ?traceparent=<uuid> query parameter to the downstream URI.
 *  3. Logs the mutated request details.
 */
@Component
public class RequestManipulationFilterFactory
        extends AbstractGatewayFilterFactory<RequestManipulationFilterFactory.Config> {

    private static final Logger log = LoggerFactory.getLogger(RequestManipulationFilterFactory.class);

    public RequestManipulationFilterFactory() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {

            // ── PRE: mutate request ────────────────────────────────────
            String traceId = java.util.UUID.randomUUID().toString();

            // 1. Add query parameter to existing URI
            URI originalUri = exchange.getRequest().getURI();
            URI mutatedUri = UriComponentsBuilder.fromUri(originalUri)
                    .queryParam("traceparent", traceId)
                    .build(true)
                    .toUri();

            // 2. Mutate the request: add header + replace URI
            ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                    .header("X-Client-Id", config.getClientId())
                    .header("X-Trace-Id", traceId)
                    .uri(mutatedUri)
                    .build();

            log.debug("[RequestManipulation PRE] clientId={}, traceId={}, uri={}",
                    config.getClientId(), traceId, mutatedUri);

            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        };
    }

    public static class Config {
        private String clientId = "default-client";

        public String getClientId() { return clientId; }
        public void setClientId(String clientId) { this.clientId = clientId; }
    }
}

