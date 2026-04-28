package io.temporaleats.common.model;

/**
 * Stages emitted by OrderWorkflow as it progresses.
 * The REST API queries this via Workflow.getStatus().
 */
public enum OrderStage {
    RECEIVED,
    VALIDATING,
    CHARGING_PAYMENT,
    AWAITING_RESTAURANT,
    RESTAURANT_REJECTED,
    PREPARING,
    DISPATCHING_DRIVER,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED,
    REFUNDED,
    CANCELLED
}
