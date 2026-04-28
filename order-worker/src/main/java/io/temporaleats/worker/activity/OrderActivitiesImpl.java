package io.temporaleats.worker.activity;

import io.temporal.failure.ApplicationFailure;
import io.temporal.spring.boot.ActivityImpl;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.activity.OrderActivities;
import io.temporaleats.common.model.OrderRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Simulated order activities. In a real app these would call out to a DB,
 * an email provider, a restaurant integration, etc. Because this is a demo,
 * we just log and occasionally fail to showcase retries / the saga path.
 */
@Component
@ActivityImpl(taskQueues = TemporalConstants.ORDER_TASK_QUEUE)
public class OrderActivitiesImpl implements OrderActivities {

    private static final Logger log = LoggerFactory.getLogger(OrderActivitiesImpl.class);

    @Override
    public void validateOrder(OrderRequest request) {
        log.info("Validating order for {} at {}", request.customerName(), request.restaurantName());
        if (request.items() == null || request.items().isEmpty()) {
            // Non-retryable: no amount of retries will fix an empty cart.
            throw ApplicationFailure.newNonRetryableFailure(
                    "Order has no items", "EmptyCart");
        }
        if (request.totalAmount() == null || request.totalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw ApplicationFailure.newNonRetryableFailure(
                    "Invalid total amount", "InvalidAmount");
        }
    }

    @Override
    public void notifyRestaurant(String orderId, String restaurantId) {
        log.info("Notifying restaurant {} about new order {}", restaurantId, orderId);
        // Real impl: push to the restaurant's POS system
    }

    @Override
    public void sendConfirmationEmail(String orderId, String customerEmail, String message) {
        log.info("Email to {}: [{}] {}", customerEmail, orderId, message);
    }
}
