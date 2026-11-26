package com.smartbilling.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(

        @NotBlank(message = "Product name is required")
        @Size(max = 150, message = "Name must not exceed 150 characters")
        String name,

        @NotBlank(message = "Barcode is required")
        @Size(max = 50, message = "Barcode must not exceed 50 characters")
        @Pattern(
                regexp = "[A-Za-z0-9-]+",
                message = "Barcode can contain only letters, numbers, and hyphens"
        )
        String barcode,

        @NotNull(message = "Price is required")
        @DecimalMin(
                value = "0.0",
                inclusive = false,
                message = "Price must be greater than zero"
        )
        @Digits(
                integer = 10,
                fraction = 2,
                message = "Price allows at most 10 integer digits and 2 decimal places"
        )
        BigDecimal price,

        @NotNull(message = "GST percentage is required")
        @DecimalMin(value = "0.0", message = "GST cannot be negative")
        @DecimalMax(value = "100.0", message = "GST cannot exceed 100")
        @Digits(
                integer = 3,
                fraction = 2,
                message = "GST allows at most 2 decimal places"
        )
        BigDecimal gstPercent,

        @NotNull(message = "Minimum stock is required")
        @Min(value = 0, message = "Minimum stock cannot be negative")
        Integer minStock
) {
}