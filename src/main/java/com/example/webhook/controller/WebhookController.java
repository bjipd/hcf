package com.example.webhook.controller;

import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Value;

import com.example.webhook.dto.PaymentWebhook;
import com.example.webhook.model.WebhookEvent;
import com.example.webhook.security.HmacService;
import com.example.webhook.security.TimestampService;
import com.example.webhook.service.WebhookEventService;
import com.example.webhook.service.WebhookProcessingService;

import jakarta.validation.Validator;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private final HmacService hmacService;

    @Value("${webhook.secret}")
    private String webhookSecret;

    private final ObjectMapper objectMapper;

    private final Validator validator;

    private final TimestampService timestampService;

    private final WebhookEventService webhookEventService;

    private final WebhookProcessingService webhookProcessingService;

    public WebhookController(
        HmacService hmacService, 
        ObjectMapper objectMapper, 
        Validator validator,
        TimestampService timestampService, 
        WebhookEventService webhookEventService,
        WebhookProcessingService webhookProcessingService
    ) {
        this.hmacService = hmacService;
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.timestampService = timestampService;
        this.webhookEventService = webhookEventService;
        this.webhookProcessingService = webhookProcessingService;
    }

    @PostMapping("/payments")
    public ResponseEntity<Map<String, Object>> receivePaymentWebhook(
        @RequestBody byte[] originalPayload,
        @RequestHeader("X-Signature") String signature,
        @RequestHeader("X-Event-Id") String eventId,
        @RequestHeader("X-Timestamp") String timestamp
    ) {
        try{
            boolean isValidTimestamp = timestampService.isTimestampValid(timestamp);

            if(!isValidTimestamp){
                return ResponseEntity.status(401).body(Map.<String, Object>of(
            "Message", "Invalid or expired webhook timestamp"));
            }

            boolean isValidSignature = hmacService.verifySignature(
                originalPayload, timestamp, webhookSecret, signature, eventId
            );

            if(!isValidSignature){
                return ResponseEntity.status(401).body(
                    Map.<String, Object>of("Message", "Invalid webhook signature")
                );
            }
        }catch(GeneralSecurityException e){
            return ResponseEntity.internalServerError().body(
                Map.<String, Object>of("Message", "Unable to verify webhook signature")
            );
        }
        
        PaymentWebhook payload; 

        try{
            payload = objectMapper.readValue(originalPayload, PaymentWebhook.class);
        }catch(JacksonException e){
            return ResponseEntity.badRequest().body(
                Map.<String, Object>of("Message", "Invalid JSON payload")
            );
        }

        if(payload == null){
            return ResponseEntity.badRequest().body(
                Map.<String, Object>of("Message", "Webhook payload cannot be null")
            );
        }

        var violations = validator.validate(payload);

        if(!violations.isEmpty()){

            Map<String, String> errors = new LinkedHashMap<>();

            for(var violation : violations){
                errors.put(violation.getPropertyPath().toString(), violation.getMessage());
            }
            
            Map<String, Object> response = new LinkedHashMap<>();

            response.put("Message", "Webhook validation failed");
            response.put("errors", errors);

            return ResponseEntity.badRequest().body(response);
        }

        //Payload 
        WebhookEvent webhookEvent = new WebhookEvent(
            UUID.randomUUID(),
            "PAYSTACK",
            eventId,
            payload.event(),
            originalPayload,
            Long.parseLong(timestamp),
            true,
            "RECEIVED",
            Instant.now().getEpochSecond(),
            null,
            null
        );

        // Save the event to SQLite.
        boolean isNewEvent = webhookEventService.recordEvent(webhookEvent);

        if(!isNewEvent){
            return ResponseEntity.ok(
                Map.<String, Object>of(
                    "Message", "Duplicate webhook event acknowledged/detected",
                    "Event ID", eventId
                )
            );
        }

        webhookProcessingService.processEvent(webhookEvent);

        Map<String, Object> response = Map.of(
            "Signature", signature,
            "Event ID", eventId,
            "Event", payload.event(),
            "Transaction ID", payload.data().transactionId()
        );
        return ResponseEntity.ok(response);
    }
}

      

