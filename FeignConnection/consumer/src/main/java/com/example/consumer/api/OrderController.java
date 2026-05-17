package com.example.consumer.api;

import com.example.consumer.service.OrderFacade;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

  private final OrderFacade orderFacade;

  public OrderController(OrderFacade orderFacade) {
    this.orderFacade = orderFacade;
  }

  @GetMapping("/api/orders/{sku}")
  public OrderResponse placeOrder(
      @PathVariable String sku,
      @RequestParam(required = false) String requestId,
      @RequestParam(defaultValue = "0") long delayMs,
      @RequestParam(defaultValue = "0") int failUntil
  ) {
    return orderFacade.placeOrder(sku, requestId, delayMs, failUntil);
  }
}

