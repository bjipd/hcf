
package com.example.webhook.model;

import java.util.UUID;

public record User(
    UUID id,
    String username,
    String email,
    String passwordHash,
    boolean enabled,
    long createdAt
) {}
