package io.temporaleats.common.model;

public record PaymentResult(
        String orderId,
        boolean approved,
        String confirmationCode,
        String reason) {}
