package com.smartbilling.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateBillRequest(

        @NotNull(message = "Request ID is required")
        UUID requestId,

        @NotEmpty(message = "The cart cannot be empty")
        @Size(max = 100, message = "A bill can contain at most 100 products")
        List<@NotNull @Valid BillItemRequest> items,

        @NotNull(message = "Discount percentage is required")
        @DecimalMin(value = "0.0", message = "Discount cannot be negative")
        @DecimalMax(value = "100.0", message = "Discount cannot exceed 100")
        @Digits(
                integer = 3,
                fraction = 2,
                message = "Discount allows at most 2 decimal places"
        )
        BigDecimal discountPercent
) {
}