package com.utcn.cmms.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentSucceededEvent(
        Integer ticketId,
        String stripePaymentIntentId,
        BigDecimal amount,
        String currency,
        LocalDateTime paidAt
) {}
