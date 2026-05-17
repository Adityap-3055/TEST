package com.demo.gateway.filters;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * RESPONSE MANIPULATION GATEWAY FILTER FACTORY
 * ──────────────────────────────────────────────
 * Named "ResponseManipulation" so it can be referenced in YAML as:
 *   filters:
 *     - ResponseManipulation=<serviceName>
 *
 * POST phase actions (runs AFTER the downstream service responds):
 *  1. Adds X-Processed-By header identifying this gateway.
 *  2. Adds X-Response-Time header with ISO-8601 timestamp.
 *  3. Adds X-Service-Name header using the configured value.
 *  4. Logs the response status and added headers.
 */
@Component
public class ResponseManipulationFilterFactory
        extends AbstractGatewayFilterFactory<ResponseManipulationFilterFactory.Config> {

    private static final Logger log = LoggerFactory.getLogger(ResponseManipulationFilterFactory.class);

    public ResponseManipulationFilterFactory() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {

            // chain.filter() forwards to downstream; .then() is the POST phase
            return chain.filter(exchange).then(Mono.fromRunnable(() -> {

                // ── POST: mutate response headers ──────────────────────
                ServerHttpResponse response = exchange.getResponse();

                String timestamp = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

                response.getHeaders().add("X-Processed-By", "api-gateway");
                response.getHeaders().add("X-Response-Time", timestamp);
                response.getHeaders().add("X-Service-Name", config.getServiceName());

                log.debug("[ResponseManipulation POST] status={}, service={}, timestamp={}",
                        response.getStatusCode(), config.getServiceName(), timestamp);
            }));
        };
    }

    public static class Config {
        private String serviceName = "unknown";

        public String getServiceName() { return serviceName; }
        public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    }
}

