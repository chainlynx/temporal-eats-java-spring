package io.temporaleats.api.dto;

/**
 * Returned immediately from POST /orders. The workflow is now running in
 * Temporal — the caller polls GET /orders/{orderId} to watch progress.
 */
public record OrderAcceptedResponse(
        String orderId,
        String stage,
        String message) {}
