package com.example.provider.api;

public record CatalogItemResponse(
    String sku,
    String stockState,
    int attempt,
    String requestId,
    String servedAt
) {}

