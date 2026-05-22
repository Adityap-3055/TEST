package com.example.logtracing.service;

import com.example.logtracing.aspect.Traced;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * BusinessService demonstrates AOP-based tracing on service-layer methods.
 * Every method annotated with @Traced will have automatic entry/exit,
 * timing, and exception logging with correlation ID context.
 */
@Service
public class BusinessService {

    private static final Logger log = LoggerFactory.getLogger(BusinessService.class);

    /**
     * Simulates a business operation with tracing.
     * The @Traced annotation triggers automatic AOP logging.
     */
    @Traced(value = "processOrder", description = "Process a customer order")
    public OrderResult processOrder(String orderId, String customerId) {
        log.debug("Processing order {} for customer {}", orderId, customerId);

        // Simulate some business logic
        try {
            Thread.sleep(100);  // Simulate processing time
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        log.debug("Order validation completed for orderId={}", orderId);

        return new OrderResult(orderId, "PROCESSED", customerId);
    }

    /**
     * Calculates pricing with tracing.
     */
    @Traced(value = "calculatePrice", description = "Calculate order pricing with discounts")
    public double calculatePrice(String orderId, int quantity, double unitPrice) {
        log.debug("Calculating price for quantity={}, unitPrice={}", quantity, unitPrice);

        double total = quantity * unitPrice;

        // Simulate discount logic
        if (quantity > 10) {
            double discount = total * 0.1;  // 10% discount
            log.debug("Applied 10% discount: {}", discount);
            total -= discount;
        }

        log.debug("Final price calculated: {}", total);
        return total;
    }

    /**
     * Validates inventory with tracing.
     */
    @Traced(value = "checkInventory", description = "Verify inventory availability")
    public boolean checkInventory(String productId, int quantity) {
        log.debug("Checking inventory for productId={}, quantity={}", productId, quantity);

        // Simulate inventory check
        boolean available = quantity <= 100;

        log.debug("Inventory check result: available={}", available);
        return available;
    }

    /**
     * Demonstrates exception handling within AOP tracing.
     */
    @Traced(value = "processPayment", description = "Process payment for order")
    public PaymentResult processPayment(String orderId, String paymentMethod, double amount) {
        log.debug("Processing payment method={}, amount={}", paymentMethod, amount);

        // Simulate payment processing
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }

        if ("INVALID_METHOD".equals(paymentMethod)) {
            throw new RuntimeException("Payment method not supported");
        }

        log.debug("Payment processed successfully for amount={}", amount);
        return new PaymentResult(orderId, "SUCCESS", amount);
    }

    // ============== Result POJOs ==============

    /**
     * Order processing result.
     */
    public static class OrderResult {
        public String orderId;
        public String status;
        public String customerId;

        public OrderResult(String orderId, String status, String customerId) {
            this.orderId = orderId;
            this.status = status;
            this.customerId = customerId;
        }

        @Override
        public String toString() {
            return "OrderResult{" +
                    "orderId='" + orderId + '\'' +
                    ", status='" + status + '\'' +
                    ", customerId='" + customerId + '\'' +
                    '}';
        }
    }

    /**
     * Payment processing result.
     */
    public static class PaymentResult {
        public String orderId;
        public String status;
        public double amount;

        public PaymentResult(String orderId, String status, double amount) {
            this.orderId = orderId;
            this.status = status;
            this.amount = amount;
        }

        @Override
        public String toString() {
            return "PaymentResult{" +
                    "orderId='" + orderId + '\'' +
                    ", status='" + status + '\'' +
                    ", amount=" + amount +
                    '}';
        }
    }
}

