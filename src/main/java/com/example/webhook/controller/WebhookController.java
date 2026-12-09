package com.example.webhook.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.webhook.dto.PaymentWebhook;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/webhook")
public class WebhookController {
    
    @PostMapping("/payments")
    public ResponseEntity<Map<String, String>> receivePaymentWebhook(
        @Valid @RequestBody PaymentWebhook payload,
        @RequestHeader("X-Signature") String signature,
        @RequestHeader("X-Event-Id") String eventId
    ) {
        Map<String, String> response = Map.of(
            "Signature", signature,
            "Event ID", eventId,
            "Event", payload.event(),
            "Transaction ID", payload.data().transactionId()
        );
        return ResponseEntity.ok(response);
    }
}

      

