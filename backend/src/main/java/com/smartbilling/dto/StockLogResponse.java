package com.smartbilling.dto;

import java.time.Instant;

public record StockLogResponse(
        Long id,
        Long productId,
        int changeQty,
        String reason,
        Instant date
) {
}