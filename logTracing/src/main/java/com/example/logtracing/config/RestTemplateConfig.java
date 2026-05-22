package com.example.logtracing.config;

import com.example.logtracing.filter.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.util.List;

/**
 * Configures a RestTemplate that automatically propagates the
 * X-Correlation-ID header on every outbound HTTP call.
 *
 * The interceptor reads the correlationId from MDC (put there by
 * CorrelationIdFilter) and injects it as a request header so that
 * downstream microservices receive the same trace ID.
 */
@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();

        // Register the propagation interceptor
        restTemplate.setInterceptors(List.of(correlationIdInterceptor()));
        return restTemplate;
    }

    /**
     * ClientHttpRequestInterceptor that reads correlationId from MDC and
     * appends it to every outbound request as the X-Correlation-ID header.
     */
    @Bean
    public ClientHttpRequestInterceptor correlationIdInterceptor() {
        return (HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
                -> {
            String correlationId = MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
            if (correlationId != null && !correlationId.isBlank()) {
                request.getHeaders().add(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId);
            }
            return execution.execute(request, body);
        };
    }
}

