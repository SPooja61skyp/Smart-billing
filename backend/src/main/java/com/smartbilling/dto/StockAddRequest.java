package com.smartbilling.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockAddRequest(

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 1000000, message = "Add at most 1000000 units per request")
        Integer quantity,

        @NotBlank(message = "Reason is required")
        @Size(max = 150, message = "Reason must not exceed 150 characters")
        String reason
) {
}