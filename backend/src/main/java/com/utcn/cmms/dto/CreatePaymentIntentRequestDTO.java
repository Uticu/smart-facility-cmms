package com.utcn.cmms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record CreatePaymentIntentRequestDTO(
        @NotNull(message = "Ticket ID is required")
        Integer ticketId,

        @NotNull(message = "Labor hours value is required")
        @DecimalMin(value = "0.00", inclusive = true, message = "Labor hours cannot be negative")
        @Digits(integer = 3, fraction = 2, message = "Labor hours must fit DECIMAL(5, 2)")
        BigDecimal laborHours,

        @Valid
        List<RequiredPartDTO> consumedParts,

        @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code (e.g., RON, EUR)")
        String currency
) {}
