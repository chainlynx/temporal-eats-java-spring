package io.temporaleats.common.model;

import java.math.BigDecimal;

public record PaymentRequest(
        String orderId,
        String customerId,
        BigDecimal amount,
        String currency) {}
