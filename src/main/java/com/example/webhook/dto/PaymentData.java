package com.example.webhook.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record PaymentData(
    @NotBlank
    String transactionId,

    @Positive
    long amount,

    @NotBlank
    String currency,

    @NotBlank
    @Email
    String customerEmail,
    
    @NotBlank
    String status
) {
    
}
