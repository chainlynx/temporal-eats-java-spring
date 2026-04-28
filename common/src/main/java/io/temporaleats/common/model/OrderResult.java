package io.temporaleats.common.model;

public record OrderResult(
        String orderId,
        boolean success,
        String message,
        String paymentConfirmation,
        String driverName) {}
