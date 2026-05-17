package com.demo.gateway.filters;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * GLOBAL PRE + POST FILTER
 * ─────────────────────────
 * Applies to EVERY route automatically (no wiring needed).
 *
 * PRE  phase : logs method, URI, and stores start-time in exchange attributes.
 * POST phase : logs elapsed time and response status after chain.filter() completes.
 */
@Component
public class LoggingGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LoggingGlobalFilter.class);
    private static final String START_TIME_ATTR = "requestStartTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        // ── PRE phase ──────────────────────────────────────────────────
        ServerHttpRequest request = exchange.getRequest();
        log.info("[PRE]  {} {} | headers: {}",
                request.getMethod(), request.getURI(), request.getHeaders().toSingleValueMap());

        exchange.getAttributes().put(START_TIME_ATTR, System.currentTimeMillis());

        // Delegate to next filter; .then() is the POST phase hook
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {

            // ── POST phase ─────────────────────────────────────────────
            long startTime = exchange.<Long>getAttribute(START_TIME_ATTR);
            long elapsed   = System.currentTimeMillis() - startTime;

            log.info("[POST] {} {} | status: {} | elapsed: {} ms",
                    request.getMethod(), request.getURI(),
                    exchange.getResponse().getStatusCode(), elapsed);
        }));
    }

    /**
     * Run before most built-in filters (lower value = higher priority).
     */
    @Override
    public int getOrder() {
        return -1;
    }
}

