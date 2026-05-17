package com.example.consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.consumer.api.OrderResponse;
import com.example.consumer.service.OrderFacade;
import java.io.IOException;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OrderFacadeFeignIntegrationTest {

  private static MockWebServer mockWebServer;

  @Autowired
  private OrderFacade orderFacade;

  @BeforeAll
  static void startServer() throws IOException {
    mockWebServer = new MockWebServer();
    mockWebServer.start();
  }

  @AfterAll
  static void stopServer() throws IOException {
    mockWebServer.shutdown();
  }

  @DynamicPropertySource
  static void registerProperties(DynamicPropertyRegistry registry) {
    registry.add("catalog.service.url", () -> mockWebServer.url("/").toString().replaceAll("/$", ""));
  }

  @Test
  void shouldRetryAndEventuallySucceed() {
    int before = mockWebServer.getRequestCount();

    mockWebServer.enqueue(new MockResponse().setResponseCode(503).setBody("temporary-1"));
    mockWebServer.enqueue(new MockResponse().setResponseCode(503).setBody("temporary-2"));
    mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBody(
        "{\"sku\":\"sku-1\",\"stockState\":\"IN_STOCK\",\"attempt\":3,\"requestId\":\"retry-ok\",\"servedAt\":\"2026-01-01T00:00:00Z\"}"
    ));

    OrderResponse response = orderFacade.placeOrder("sku-1", "retry-ok", 0, 0);

    assertEquals("CREATED", response.orderStatus());
    assertEquals("IN_STOCK", response.catalogItem().stockState());
    assertEquals(3, mockWebServer.getRequestCount() - before);
  }

  @Test
  void shouldUseFallbackWhenAllRetriesFail() {
    int before = mockWebServer.getRequestCount();

    mockWebServer.enqueue(new MockResponse().setResponseCode(503).setBody("temporary-1"));
    mockWebServer.enqueue(new MockResponse().setResponseCode(503).setBody("temporary-2"));
    mockWebServer.enqueue(new MockResponse().setResponseCode(503).setBody("temporary-3"));

    OrderResponse response = orderFacade.placeOrder("sku-2", "fallback-1", 0, 0);

    assertEquals("CREATED_WITH_FALLBACK", response.orderStatus());
    assertEquals("FALLBACK", response.catalogItem().stockState());
    assertEquals(3, mockWebServer.getRequestCount() - before);
  }

  @Test
  void shouldOpenCircuitBreakerAfterRepeatedFailures() {
    int before = mockWebServer.getRequestCount();

    for (int i = 0; i < 20; i++) {
      mockWebServer.enqueue(new MockResponse().setResponseCode(503).setBody("temporary-" + i));
    }

    for (int i = 1; i <= 5; i++) {
      OrderResponse response = orderFacade.placeOrder("sku-3", "cb-" + i, 0, 0);
      assertEquals("CREATED_WITH_FALLBACK", response.orderStatus());
    }

    int beforeSixthCall = mockWebServer.getRequestCount();
    OrderResponse sixth = orderFacade.placeOrder("sku-3", "cb-6", 0, 0);

    assertEquals("CREATED_WITH_FALLBACK", sixth.orderStatus());
    assertEquals(beforeSixthCall, mockWebServer.getRequestCount());
    assertEquals(15, beforeSixthCall - before);
  }
}

