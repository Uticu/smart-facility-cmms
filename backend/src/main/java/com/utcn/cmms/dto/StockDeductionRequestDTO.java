package com.utcn.cmms.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockDeductionRequestDTO(
        @NotNull(message = "Quantity is required")
        @Positive(message = "Deduction quantity must be greater than zero")
        Integer quantity,

        Integer expectedVersion
) {}
