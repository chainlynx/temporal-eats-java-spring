package io.temporaleats.common.model;

import java.math.BigDecimal;

public record RefundRequest(
        String orderId,
        String originalConfirmationCode,
        BigDecimal amount,
        String reason) {}
