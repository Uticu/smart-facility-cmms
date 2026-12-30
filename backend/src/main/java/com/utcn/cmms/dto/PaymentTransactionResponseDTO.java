package com.utcn.cmms.dto;

import com.utcn.cmms.enums.PaymentStatus;
import com.utcn.cmms.model.PaymentTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentTransactionResponseDTO(
        String paymentIntentId,
        Integer ticketId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        LocalDateTime createdAt,
        LocalDateTime paidAt
) {
    public static PaymentTransactionResponseDTO fromEntity(PaymentTransaction tx) {
        return new PaymentTransactionResponseDTO(
                tx.getStripePaymentIntentId(),
                tx.getTicketId(),
                tx.getAmount(),
                tx.getCurrency(),
                tx.getStatus(),
                tx.getCreatedAt(),
                tx.getPaidAt()
        );
    }
}
