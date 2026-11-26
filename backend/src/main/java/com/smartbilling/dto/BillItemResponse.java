package com.smartbilling.dto;

import java.math.BigDecimal;

public record BillItemResponse(
        Long productId,
        String productName,
        String barcode,
        int quantity,
        BigDecimal price,
        BigDecimal gstPercent,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal gstAmount,
        BigDecimal lineTotal
) {
}