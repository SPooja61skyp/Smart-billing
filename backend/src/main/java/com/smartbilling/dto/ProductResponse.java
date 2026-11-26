package com.smartbilling.dto;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String name,
        String barcode,
        BigDecimal price,
        BigDecimal gstPercent,
        int stockQty,
        int minStock
) {
}