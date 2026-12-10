package com.example.webhook.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PaymentWebhook(
    @NotBlank
    String event,

    @NotNull // because it has int and double fields, we use NotNull to ensure the object is not null
    @Valid //we use valid for objects that have their own validation constraints
    PaymentData data
) {
    
}
