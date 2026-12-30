package com.utcn.cmms.config;

import com.stripe.Stripe;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class StripeConfig {

    @Value("${stripe.secret-key}")
    private String secretKey;

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    @Value("${application.payment.currency:RON}")
    private String defaultCurrency;

    @Value("${application.payment.hourly-rate:150.00}")
    private BigDecimal hourlyRate;

    @PostConstruct
    public void init() {
        Stripe.apiKey = secretKey;
    }

    public String getWebhookSecret() {
        return webhookSecret;
    }

    public String getDefaultCurrency() {
        return defaultCurrency;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }
}
