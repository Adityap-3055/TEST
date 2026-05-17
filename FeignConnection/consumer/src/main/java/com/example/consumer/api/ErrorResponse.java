package com.example.consumer.api;

import java.time.Instant;

public record ErrorResponse(
    Instant timestamp,
    String code,
    String message,
    String path,
    Integer upstreamStatus
) {}

