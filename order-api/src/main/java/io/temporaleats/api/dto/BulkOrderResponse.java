package io.temporaleats.api.dto;

import java.util.List;

public record BulkOrderResponse(
        int started,
        List<String> orderIds) {}
