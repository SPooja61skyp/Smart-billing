package com.smartbilling.dto;

import java.math.BigDecimal;

public record MonthlySalesResponse(
        int year,
        int month,
        long billCount,
        BigDecimal salesTotal
) {
}