package com.smartbilling.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BillResponse(
        Long id,
        UUID requestId,
        Instant billDate,
        Long cashierId,
        BigDecimal subtotal,
        BigDecimal gstTotal,
        BigDecimal discount,
        BigDecimal grandTotal,
        List<BillItemResponse> items
) {
}