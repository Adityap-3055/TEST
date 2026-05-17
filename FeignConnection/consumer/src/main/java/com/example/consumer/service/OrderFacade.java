package com.example.consumer.service;

import com.example.consumer.api.OrderResponse;
import com.example.consumer.client.CatalogClient;
import com.example.consumer.client.CatalogItemResponse;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class OrderFacade {

  private final CatalogClient catalogClient;

  public OrderFacade(CatalogClient catalogClient) {
    this.catalogClient = catalogClient;
  }

  public OrderResponse placeOrder(String sku, String requestId, long delayMs, int failUntil) {
    String effectiveRequestId = StringUtils.hasText(requestId) ? requestId : UUID.randomUUID().toString();
    CatalogItemResponse item = catalogClient.getCatalogItem(sku, effectiveRequestId, delayMs, failUntil);
    String orderStatus = "FALLBACK".equals(item.stockState()) ? "CREATED_WITH_FALLBACK" : "CREATED";

    return new OrderResponse(
        "order-" + UUID.randomUUID(),
        sku,
        orderStatus,
        effectiveRequestId,
        item
    );
  }
}

