package com.example.consumer.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CatalogClientFallbackFactoryTest {

  @Test
  void shouldReturnFallbackCatalogResponse() {
    CatalogClientFallbackFactory factory = new CatalogClientFallbackFactory();

    CatalogClient fallbackClient = factory.create(new RuntimeException("simulated timeout"));
    CatalogItemResponse response = fallbackClient.getCatalogItem("sku-1", "req-1", 0, 0);

    assertEquals("sku-1", response.sku());
    assertEquals("FALLBACK", response.stockState());
    assertEquals(-1, response.attempt());
    assertEquals("req-1", response.requestId());
  }
}

