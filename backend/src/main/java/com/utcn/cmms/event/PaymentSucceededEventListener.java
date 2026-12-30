package com.utcn.cmms.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PaymentSucceededEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentSucceededEventListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePaymentSucceeded(PaymentSucceededEvent event) {
        // Placeholder pana cand Student 2 conecteaza listener-ul pentru tranzitia tichetului la CLOSED.
        log.info(
                "PAYMENT SUCCEEDED EVENT - Ticket #{}, PaymentIntent: {}, Amount: {} {}, PaidAt: {}",
                event.ticketId(),
                event.stripePaymentIntentId(),
                event.amount(),
                event.currency(),
                event.paidAt()
        );
    }
}
