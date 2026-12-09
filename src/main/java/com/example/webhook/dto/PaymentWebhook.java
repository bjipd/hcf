package com.example.webhook.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PaymentWebhook(
    @NotBlank
    String event,

    @NotNull
    @Valid
    PaymentData data
) {
    
}
