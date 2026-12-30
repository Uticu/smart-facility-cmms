package com.utcn.cmms.service;

import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.PaymentIntent;
import com.stripe.model.StripeObject;
import com.stripe.net.Webhook;
import com.stripe.param.PaymentIntentCreateParams;
import com.utcn.cmms.config.StripeConfig;
import com.utcn.cmms.dto.CreatePaymentIntentRequestDTO;
import com.utcn.cmms.dto.CreatePaymentIntentResponseDTO;
import com.utcn.cmms.dto.PaymentTransactionResponseDTO;
import com.utcn.cmms.dto.RequiredPartDTO;
import com.utcn.cmms.enums.PaymentStatus;
import com.utcn.cmms.event.PaymentSucceededEvent;
import com.utcn.cmms.model.InventoryItem;
import com.utcn.cmms.model.PaymentTransaction;
import com.utcn.cmms.repository.InventoryRepository;
import com.utcn.cmms.repository.PaymentTransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentTransactionRepository paymentRepository;
    private final InventoryRepository inventoryRepository;
    private final StripeConfig stripeConfig;
    private final ApplicationEventPublisher eventPublisher;

    public PaymentService(
            PaymentTransactionRepository paymentRepository,
            InventoryRepository inventoryRepository,
            StripeConfig stripeConfig,
            ApplicationEventPublisher eventPublisher
    ) {
        this.paymentRepository = paymentRepository;
        this.inventoryRepository = inventoryRepository;
        this.stripeConfig = stripeConfig;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public CreatePaymentIntentResponseDTO createPaymentIntent(CreatePaymentIntentRequestDTO request) {
        return createPaymentIntent(
                request.ticketId(),
                request.laborHours(),
                request.consumedParts(),
                request.currency()
        );
    }

    @Transactional
    public CreatePaymentIntentResponseDTO createPaymentIntent(
            Integer ticketId,
            BigDecimal laborHours,
            List<RequiredPartDTO> consumedParts,
            String requestedCurrency
    ) {
        if (paymentRepository.existsByTicketIdAndStatus(ticketId, PaymentStatus.SUCCEEDED)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ticket #" + ticketId + " has already been paid"
            );
        }

        BigDecimal totalAmount = calculateTotalAmount(laborHours, consumedParts);
        if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment total amount must be greater than zero"
            );
        }

        String currency = (requestedCurrency != null && !requestedCurrency.isBlank())
                ? requestedCurrency.trim().toUpperCase(Locale.ROOT)
                : stripeConfig.getDefaultCurrency().trim().toUpperCase(Locale.ROOT);

        long amountInMinorUnits = totalAmount.movePointRight(2).longValueExact();

        PaymentIntent paymentIntent;
        try {
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(amountInMinorUnits)
                    .setCurrency(currency.toLowerCase(Locale.ROOT))
                    .putMetadata("ticketId", String.valueOf(ticketId))
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                    .setEnabled(true)
                                    .build()
                    )
                    .build();

            paymentIntent = PaymentIntent.create(params);
        } catch (StripeException ex) {
            log.error("Failed to create Stripe PaymentIntent for ticket #{}: {}", ticketId, ex.getMessage());
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to initialize payment with Stripe: " + ex.getMessage(),
                    ex
            );
        }

        PaymentTransaction tx = new PaymentTransaction();
        tx.setTicketId(ticketId);
        tx.setStripePaymentIntentId(paymentIntent.getId());
        tx.setAmount(totalAmount);
        tx.setCurrency(currency);
        tx.setStatus(PaymentStatus.PENDING);

        PaymentTransaction saved = paymentRepository.save(tx);

        return new CreatePaymentIntentResponseDTO(
                paymentIntent.getClientSecret(),
                saved.getStripePaymentIntentId(),
                saved.getTicketId(),
                saved.getAmount(),
                saved.getCurrency(),
                saved.getStatus()
        );
    }

    @Transactional
    public void handleWebhookEvent(byte[] rawPayloadBytes, String signatureHeader) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing Stripe-Signature header");
        }

        String payload = new String(rawPayloadBytes, StandardCharsets.UTF_8);
        Event event;
        try {
            event = Webhook.constructEvent(payload, signatureHeader, stripeConfig.getWebhookSecret());
        } catch (SignatureVerificationException ex) {
            log.warn("Rejected webhook with invalid Stripe signature: {}", ex.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Stripe webhook signature", ex);
        } catch (Exception ex) {
            log.warn("Rejected malformed Stripe webhook payload: {}", ex.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Stripe webhook payload", ex);
        }

        switch (event.getType()) {
            case "payment_intent.succeeded" -> handlePaymentSucceeded(event);
            case "payment_intent.payment_failed" -> handlePaymentFailed(event);
            default -> log.debug("Ignoring unhandled Stripe event type: {}", event.getType());
        }
    }

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponseDTO> getPaymentsByTicket(Integer ticketId) {
        return paymentRepository.findByTicketId(ticketId).stream()
                .map(PaymentTransactionResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaymentTransactionResponseDTO getPaymentByIntentId(String paymentIntentId) {
        PaymentTransaction tx = paymentRepository.findByStripePaymentIntentId(paymentIntentId.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment transaction not found for intent: " + paymentIntentId
                ));
        return PaymentTransactionResponseDTO.fromEntity(tx);
    }

    private void handlePaymentSucceeded(Event event) {
        PaymentIntent paymentIntent = extractPaymentIntent(event);
        Optional<PaymentTransaction> optionalTx =
                paymentRepository.findByStripePaymentIntentId(paymentIntent.getId());

        if (optionalTx.isEmpty()) {
            log.warn("Received payment_intent.succeeded for unknown PaymentIntent: {}", paymentIntent.getId());
            return;
        }

        PaymentTransaction tx = optionalTx.get();

        // Idempotența: ignora retransmiterile duplicate de la Stripe
        if (tx.getStatus() == PaymentStatus.SUCCEEDED) {
            log.info("Ignoring duplicate payment_intent.succeeded for intent: {}", paymentIntent.getId());
            return;
        }

        Integer ticketId = extractTicketIdFromMetadata(paymentIntent, tx.getTicketId());
        LocalDateTime paidAt = LocalDateTime.now();

        tx.setStatus(PaymentStatus.SUCCEEDED);
        tx.setPaidAt(paidAt);
        paymentRepository.save(tx);

        eventPublisher.publishEvent(new PaymentSucceededEvent(
                ticketId,
                tx.getStripePaymentIntentId(),
                tx.getAmount(),
                tx.getCurrency(),
                paidAt
        ));
    }

    private void handlePaymentFailed(Event event) {
        PaymentIntent paymentIntent = extractPaymentIntent(event);
        Optional<PaymentTransaction> optionalTx =
                paymentRepository.findByStripePaymentIntentId(paymentIntent.getId());

        if (optionalTx.isEmpty()) {
            log.warn("Received payment_intent.payment_failed for unknown PaymentIntent: {}", paymentIntent.getId());
            return;
        }

        PaymentTransaction tx = optionalTx.get();
        if (tx.getStatus() == PaymentStatus.SUCCEEDED) {
            log.warn("Ignoring late payment_intent.payment_failed for already SUCCEEDED intent: {}", paymentIntent.getId());
            return;
        }

        tx.setStatus(PaymentStatus.FAILED);
        paymentRepository.save(tx);
        log.info("Marked payment intent {} (ticket #{}) as FAILED", paymentIntent.getId(), tx.getTicketId());
    }

    private PaymentIntent extractPaymentIntent(Event event) {
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        StripeObject stripeObject;

        if (deserializer.getObject().isPresent()) {
            stripeObject = deserializer.getObject().get();
        } else {
            try {
                stripeObject = deserializer.deserializeUnsafe();
            } catch (EventDataObjectDeserializationException ex) {
                log.error("Failed to deserialize Stripe PaymentIntent: {}", ex.getMessage(), ex);
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Failed to deserialize Stripe PaymentIntent object",
                        ex
                );
            }
        }

        if (!(stripeObject instanceof PaymentIntent paymentIntent)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unexpected Stripe event payload type: " + stripeObject.getClass().getSimpleName()
            );
        }

        return paymentIntent;
    }

    private Integer extractTicketIdFromMetadata(PaymentIntent paymentIntent, Integer fallbackTicketId) {
        Map<String, String> metadata = paymentIntent.getMetadata();
        if (metadata == null || !metadata.containsKey("ticketId")) {
            return fallbackTicketId;
        }
        try {
            return Integer.valueOf(metadata.get("ticketId"));
        } catch (NumberFormatException ex) {
            log.warn("Invalid ticketId metadata '{}' on PaymentIntent {}", metadata.get("ticketId"), paymentIntent.getId());
            return fallbackTicketId;
        }
    }

    private BigDecimal calculateTotalAmount(BigDecimal laborHours, List<RequiredPartDTO> consumedParts) {
        BigDecimal laborTotal = laborHours
                .multiply(stripeConfig.getHourlyRate());

        Map<String, Integer> aggregatedParts = new LinkedHashMap<>();
        if (consumedParts != null) {
            for (RequiredPartDTO part : consumedParts) {
                if (part.sku() == null || part.sku().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Part SKU cannot be blank");
                }
                if (part.quantity() == null || part.quantity() <= 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Part quantity must be positive");
                }
                aggregatedParts.merge(part.sku().trim(), part.quantity(), Integer::sum);
            }
        }

        BigDecimal partsTotal = BigDecimal.ZERO;
        for (Map.Entry<String, Integer> entry : aggregatedParts.entrySet()) {
            InventoryItem item = inventoryRepository.findBySku(entry.getKey())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Inventory item not found with SKU: " + entry.getKey()
                    ));
            partsTotal = partsTotal.add(
                    item.getUnitPrice().multiply(BigDecimal.valueOf(entry.getValue()))
            );
        }

        return laborTotal.add(partsTotal).setScale(2, RoundingMode.HALF_UP);
    }
}
