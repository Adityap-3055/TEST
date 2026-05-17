package com.example.consumer.config;

import com.example.consumer.exception.DownstreamServiceException;
import feign.Response;
import feign.RetryableException;
import feign.codec.ErrorDecoder;
import java.util.Set;

public class CatalogErrorDecoder implements ErrorDecoder {

  private static final Set<Integer> RETRIABLE_STATUSES = Set.of(429, 502, 503, 504);

  @Override
  public Exception decode(String methodKey, Response response) {
    String message = "Catalog service error: status=" + response.status() + ", method=" + methodKey;

    if (RETRIABLE_STATUSES.contains(response.status())) {
      return new RetryableException(
          response.status(),
          message,
          response.request().httpMethod(),
          (Long) null,
          response.request()
      );
    }

    return new DownstreamServiceException(message, response.status());
  }
}

