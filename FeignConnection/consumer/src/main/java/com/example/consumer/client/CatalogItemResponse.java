package com.example.consumer.client;

public record CatalogItemResponse(
    String sku,
    String stockState,
    int attempt,
    String requestId,
    String servedAt
) {}

