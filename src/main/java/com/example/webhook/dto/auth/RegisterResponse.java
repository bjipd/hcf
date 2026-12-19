package com.example.webhook.dto.auth;

import java.util.UUID;

public record RegisterResponse(
    String message,
    UUID userId
) {}