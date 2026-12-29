package com.utcn.cmms.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record InventoryItemUpdateDTO(
        @NotBlank(message = "Part name is required")
        @Size(max = 100, message = "Part name must not exceed 100 characters")
        String name,

        String description,

        @NotNull(message = "Minimum restock threshold is required")
        @PositiveOrZero(message = "Minimum restock threshold cannot be negative")
        Integer minRestockThreshold,

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.00", inclusive = true, message = "Unit price cannot be negative")
        @Digits(integer = 8, fraction = 2, message = "Unit price must have at most 8 integer digits and 2 decimals")
        BigDecimal unitPrice,

        Integer expectedVersion
) {}
