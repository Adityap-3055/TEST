package com.example.consumer.api;

import com.example.consumer.client.CatalogItemResponse;

public record OrderResponse(
    String orderId,
    String sku,
    String orderStatus,
    String requestId,
    CatalogItemResponse catalogItem
) {}

