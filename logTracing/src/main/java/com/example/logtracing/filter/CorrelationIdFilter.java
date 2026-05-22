package com.example.logtracing.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * Servlet filter that:
 * 1. Reads the X-Correlation-ID header from the incoming request.
 * 2. Generates a new UUID if the header is absent.
 * 3. Stores the ID in MDC so every log line in this request thread
 *    automatically includes "correlationId" in the JSON output.
 * 4. Echoes the ID back in the response header.
 * 5. Clears MDC after the request to prevent thread-pool leakage.
 */
@Component
@Order(1)
public class CorrelationIdFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);

    /** HTTP header name used to carry the correlation / trace ID. */
    public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

    /** MDC key under which the ID will be stored. */
    public static final String CORRELATION_ID_MDC_KEY = "correlationId";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest  httpReq  = (HttpServletRequest)  request;
        HttpServletResponse httpResp = (HttpServletResponse) response;

        try {
            // --- 1. Extract or generate the correlation ID ---
            String correlationId = httpReq.getHeader(CORRELATION_ID_HEADER);
            if (correlationId == null || correlationId.isBlank()) {
                correlationId = UUID.randomUUID().toString();
                log.debug("No {} header found – generated new correlationId: {}",
                        CORRELATION_ID_HEADER, correlationId);
            } else {
                log.debug("Received {} header: {}", CORRELATION_ID_HEADER, correlationId);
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
}

