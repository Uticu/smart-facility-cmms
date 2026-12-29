package com.utcn.cmms.dto;

import jakarta.validation.constraints.NotNull;

public record StockAdjustmentRequestDTO(
        @NotNull(message = "Adjustment delta is required")
        Integer delta,

        Integer expectedVersion
) {}
