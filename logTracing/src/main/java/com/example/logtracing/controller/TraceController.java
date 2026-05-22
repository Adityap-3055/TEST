package com.example.logtracing.controller;

import com.example.logtracing.filter.CorrelationIdFilter;
import com.example.logtracing.service.BusinessService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Sample controller that demonstrates:
 *  - Structured JSON logging (correlationId appears automatically via MDC)
 *  - Making a downstream call with the correlation ID propagated in the header
 *  - AOP-based method tracing via BusinessService
 */
@RestController
@RequestMapping("/api")
public class TraceController {

    private static final Logger log = LoggerFactory.getLogger(TraceController.class);

    private final RestTemplate restTemplate;
    private final BusinessService businessService;

    public TraceController(RestTemplate restTemplate, BusinessService businessService) {
        this.restTemplate = restTemplate;
        this.businessService = businessService;
    }

    /**
     * GET /api/trace
     *
     * Logs entry and exit. The correlationId is automatically embedded in
     * every JSON log line because CorrelationIdFilter stored it in MDC.
     */
    @GetMapping("/trace")
    public ResponseEntity<Map<String, String>> trace() {
        // correlationId is already in MDC – just log normally
        log.info("Received /api/trace request");

        String correlationId = MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);

        // Simulate some business logic with structured log fields
        log.info("Processing business logic for correlationId={}", correlationId);

        // Demonstrate outbound call with header propagation.
        // The RestTemplate interceptor will inject X-Correlation-ID automatically.
        // (Using httpbin.org as a public echo service; swap for your downstream URL)
        try {
            log.info("Calling downstream service – header will be propagated automatically");
            String downstreamUrl = "https://httpbin.org/headers";
            ResponseEntity<String> downstreamResponse =
                    restTemplate.getForEntity(downstreamUrl, String.class);
            log.info("Downstream responded with status={}", downstreamResponse.getStatusCode());
        } catch (Exception ex) {
            // Expected if there is no network – just log and continue
            log.warn("Downstream call skipped (no network or service unavailable): {}", ex.getMessage());
        }

        log.info("Finished processing /api/trace request");

        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "correlationId", correlationId != null ? correlationId : "unknown"
        ));
    }

    /**
     * GET /api/health
     * Simple liveness check – also demonstrates MDC correlation in health logs.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        log.info("Health check requested");
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    /**
     * POST /api/process-order
     *
     * Demonstrates AOP tracing by calling BusinessService methods, which are
     * annotated with @Traced. The AOP aspect will automatically log:
     *  - Method entry with arguments
     *  - Execution time
     *  - Return value
     *  - Any exceptions
     *
     * All logs include the correlationId from MDC automatically.
     */
    @PostMapping("/process-order")
    public ResponseEntity<Map<String, Object>> processOrder(
            @RequestBody OrderRequest request) {

        log.info("Processing order request: orderId={}", request.orderId);

        // These calls to businessService methods are intercepted by TracingAspect
        // because they are annotated with @Traced. You'll see automatic entry/exit logs.
        try {
            // Simulate an order processing workflow
            boolean inventoryOk = businessService.checkInventory(
                    request.productId, request.quantity);

            if (!inventoryOk) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "Insufficient inventory",
                        "productId", request.productId,
                        "quantity", request.quantity
                ));
            }

            double price = businessService.calculatePrice(
                    request.orderId, request.quantity, request.unitPrice);

            BusinessService.PaymentResult paymentResult = businessService.processPayment(
                    request.orderId, "CREDIT_CARD", price);

            BusinessService.OrderResult orderResult = businessService.processOrder(
                    request.orderId, request.customerId);

            log.info("Order processing completed successfully: orderId={}", request.orderId);

            return ResponseEntity.ok(Map.of(
                    "status", "order_processed",
                    "order", orderResult,
                    "payment", paymentResult,
                    "totalPrice", price
            ));

        } catch (Exception ex) {
            log.error("Order processing failed: {}", ex.getMessage(), ex);
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", ex.getMessage(),
                    "orderId", request.orderId
            ));
        }
    }

    /**
     * GET /api/demo-aop-exception/{paymentMethod}
     *
     * Demonstrates AOP exception handling. Calling with paymentMethod="INVALID_METHOD"
     * will trigger an exception inside a @Traced method, which the AOP aspect will
     * automatically log with TRACE_EXCEPTION level.
     */
    @GetMapping("/demo-aop-exception/{paymentMethod}")
    public ResponseEntity<Map<String, String>> demoAopException(
            @PathVariable String paymentMethod) {

        log.info("Demonstrating AOP exception handling with paymentMethod={}", paymentMethod);

        try {
            // This method is @Traced, so the exception will be logged by the AOP aspect
            businessService.processPayment("ORDER-999", paymentMethod, 99.99);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Payment processed"
            ));

        } catch (Exception ex) {
            log.warn("Expected exception caught in controller: {}", ex.getMessage());
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", ex.getMessage(),
                    "hint", "Try with paymentMethod=INVALID_METHOD to see exception logging"
            ));
        }
    }

    // ============== Request POJO ==============

    /**
     * Request body for order processing.
     */
    public static class OrderRequest {
        public String orderId;
        public String customerId;
        public String productId;
        public int quantity;
        public double unitPrice;

        @Override
        public String toString() {
            return "OrderRequest{" +
                    "orderId='" + orderId + '\'' +
                    ", customerId='" + customerId + '\'' +
                    ", productId='" + productId + '\'' +
                    ", quantity=" + quantity +
                    ", unitPrice=" + unitPrice +
                    '}';
        }
    }
}

