package com.smartbilling.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TodaySalesResponse(
        LocalDate date,
        long billCount,
        BigDecimal salesTotal
) {
}