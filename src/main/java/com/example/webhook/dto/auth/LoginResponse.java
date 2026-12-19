
package com.example.webhook.dto.auth;

public record LoginResponse(
    String accessToken,
    String tokenType,
    long expiresIn
) {}
