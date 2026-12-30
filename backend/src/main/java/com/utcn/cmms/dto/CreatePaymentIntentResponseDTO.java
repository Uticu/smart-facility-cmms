package com.utcn.cmms.dto;

import com.utcn.cmms.enums.PaymentStatus;

import java.math.BigDecimal;

public record CreatePaymentIntentResponseDTO(
        String clientSecret,
        String paymentIntentId,
        Integer ticketId,
        BigDecimal amount,
        String currency,
        PaymentStatus status
) {}
