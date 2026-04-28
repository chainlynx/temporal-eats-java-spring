package io.temporaleats.common.model;

import java.math.BigDecimal;
import java.util.List;

/** The inbound order request used by REST and the workflow. */
public record OrderRequest(
        String customerId,
        String customerName,
        String restaurantId,
        String restaurantName,
        List<OrderItem> items,
        BigDecimal totalAmount,
        String deliveryAddress) {

    public record OrderItem(String name, int quantity, BigDecimal price) {}
}
