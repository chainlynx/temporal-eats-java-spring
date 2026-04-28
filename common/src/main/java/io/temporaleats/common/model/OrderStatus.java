package io.temporaleats.common.model;

import java.util.List;

/**
 * Snapshot of workflow state returned by the query method.
 * This is what the UI polls to render live progress.
 */
public record OrderStatus(
        String orderId,
        OrderStage stage,
        String restaurantName,
        String customerName,
        List<StageEvent> timeline,
        String paymentConfirmation,
        String driverName,
        String failureReason) {

    public record StageEvent(OrderStage stage, long epochMillis, String detail) {}
}
