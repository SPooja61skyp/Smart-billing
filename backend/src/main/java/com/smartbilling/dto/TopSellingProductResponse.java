package com.smartbilling.dto;

import java.math.BigDecimal;

public record TopSellingProductResponse(
        Long productId,
        String productName,
        long quantitySold,
        BigDecimal salesTotal
) {
}