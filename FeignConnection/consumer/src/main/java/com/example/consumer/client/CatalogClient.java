package com.example.consumer.client;

import com.example.consumer.config.CatalogFeignConfiguration;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(
    name = "catalogClient",
    url = "${catalog.service.url}",
    configuration = CatalogFeignConfiguration.class,
    fallbackFactory = CatalogClientFallbackFactory.class
)
public interface CatalogClient {

  @GetMapping("/api/catalog/{sku}")
  CatalogItemResponse getCatalogItem(
      @PathVariable("sku") String sku,
      @RequestParam("requestId") String requestId,
      @RequestParam(value = "delayMs", defaultValue = "0") long delayMs,
      @RequestParam(value = "failUntil", defaultValue = "0") int failUntil
  );
}

