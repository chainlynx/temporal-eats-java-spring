package io.temporaleats.common;

/**
 * Shared constants for task queues, namespaces, and Nexus endpoints.
 * Keeps the worker, api, and nexus service in agreement on wire names.
 */
public final class TemporalConstants {

    private TemporalConstants() {}

    // Namespaces -------------------------------------------------------------
    public static final String ORDERS_NAMESPACE  = "orders";
    public static final String PAYMENTS_NAMESPACE = "payments";

    // Task queues ------------------------------------------------------------
    public static final String ORDER_TASK_QUEUE    = "order-tq";
    public static final String KITCHEN_TASK_QUEUE  = "kitchen-tq";
    public static final String DELIVERY_TASK_QUEUE = "delivery-tq";
    public static final String PAYMENT_TASK_QUEUE  = "payment-tq";

    // Nexus ------------------------------------------------------------------
    /** The Nexus endpoint name, registered in the Temporal cluster once. */
    public static final String PAYMENT_NEXUS_ENDPOINT = "payments-nexus";
}
