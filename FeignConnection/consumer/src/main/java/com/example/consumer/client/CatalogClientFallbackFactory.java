package com.example.consumer.client;

import com.example.consumer.exception.DownstreamServiceException;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class CatalogClientFallbackFactory implements FallbackFactory<CatalogClient> {

  private static final Logger log = LoggerFactory.getLogger(CatalogClientFallbackFactory.class);

  @Override
  public CatalogClient create(Throwable cause) {
    // Non-retryable downstream errors (4xx) must NOT be swallowed by the fallback.
    // Re-throw them so GlobalExceptionHandler can return a meaningful error response.
    if (cause instanceof DownstreamServiceException dse) {
      log.warn("CatalogClient non-retryable error ({}), propagating: {}", dse.getUpstreamStatus(), cause.getMessage());
      return (sku, requestId, delayMs, failUntil) -> { throw dse; };
    }

    // Transient failures (timeout, 503, circuit open) → return degraded response
    log.warn("CatalogClient fallback triggered (transient/circuit): {}", cause.getMessage());
    return (sku, requestId, delayMs, failUntil) -> new CatalogItemResponse(
        sku,
        "FALLBACK",
        -1,
        requestId,
        Instant.now().toString()
    );
  }
}


