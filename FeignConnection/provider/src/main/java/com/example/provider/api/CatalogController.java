package com.example.provider.api;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CatalogController {

  private final ConcurrentHashMap<String, AtomicInteger> requestAttempts = new ConcurrentHashMap<>();

  @GetMapping("/api/catalog/{sku}")
  public CatalogItemResponse getCatalogItem(
      @PathVariable String sku,
      @RequestParam(defaultValue = "0") long delayMs,
      @RequestParam(defaultValue = "0") int failUntil,
      @RequestParam(required = false) String requestId
  ) {
    if (!StringUtils.hasText(requestId)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "requestId is required for this demo");
    }

    if (delayMs > 0) {
      try {
        Thread.sleep(delayMs);
      } catch (InterruptedException ex) {
        Thread.currentThread().interrupt();
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Thread interrupted", ex);
      }
    }

    int attempt = requestAttempts
        .computeIfAbsent(requestId + ":" + sku, key -> new AtomicInteger(0))
        .incrementAndGet();

    if (attempt <= failUntil) {
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE,
          "Simulated transient failure. attempt=" + attempt + ", failUntil=" + failUntil
      );
    }

    return new CatalogItemResponse(
        sku,
        "IN_STOCK",
        attempt,
        requestId,
        Instant.now().toString()
    );
  }
}

