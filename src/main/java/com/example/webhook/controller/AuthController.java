
package com.example.webhook.controller;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import com.example.webhook.dto.auth.LoginRequest;
import com.example.webhook.dto.auth.LoginResponse;
import com.example.webhook.dto.auth.RegisterRequest;
import com.example.webhook.dto.auth.RegisterResponse;
import com.example.webhook.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
        @Valid @RequestBody RegisterRequest request
    ) {
        UUID userId = authService.register(request);

        RegisterResponse response = new RegisterResponse(
            "User registered successfully",
            userId
        );

        return ResponseEntity
            .created(URI.create("/api/users/" + userId))
            .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
        @Valid @RequestBody LoginRequest request
    ) {
        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }
}
