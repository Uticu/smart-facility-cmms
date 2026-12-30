package com.utcn.cmms.controller;

import com.utcn.cmms.dto.CreatePaymentIntentRequestDTO;
import com.utcn.cmms.dto.CreatePaymentIntentResponseDTO;
import com.utcn.cmms.dto.PaymentTransactionResponseDTO;
import com.utcn.cmms.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create-intent")
    @PreAuthorize("hasAnyRole('CLIENT', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<CreatePaymentIntentResponseDTO> createPaymentIntent(
            @Valid @RequestBody CreatePaymentIntentRequestDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.createPaymentIntent(request));
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(
            @RequestBody byte[] rawPayload,
            @RequestHeader(value = "Stripe-Signature", required = false) String signatureHeader
    ) {
        paymentService.handleWebhookEvent(rawPayload, signatureHeader);
        return ResponseEntity.ok("Webhook processed");
    }

    @GetMapping("/ticket/{ticketId}")
    @PreAuthorize("hasAnyRole('CLIENT', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<List<PaymentTransactionResponseDTO>> getPaymentsByTicket(
            @PathVariable Integer ticketId
    ) {
        return ResponseEntity.ok(paymentService.getPaymentsByTicket(ticketId));
    }

    @GetMapping("/{paymentIntentId}")
    @PreAuthorize("hasAnyRole('CLIENT', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<PaymentTransactionResponseDTO> getPaymentByIntentId(
            @PathVariable String paymentIntentId
    ) {
        return ResponseEntity.ok(paymentService.getPaymentByIntentId(paymentIntentId));
    }
}
