
//This file allows an administrator to manage failed outbox events.

package com.example.webhook.controller;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.webhook.service.OutboxEventService;

@RestController
@RequestMapping("/admin/outbox")
public class OutboxAdminController {

    private final OutboxEventService outboxEventService;

    public OutboxAdminController(OutboxEventService outboxEventService) {
        this.outboxEventService = outboxEventService;
    }

    @PostMapping("/{outboxEventId}/retry")
    public ResponseEntity<Map<String, String>> retryExhaustedEvent(
        @PathVariable UUID outboxEventId
    ) {

        boolean retried = outboxEventService.retryExhaustedEvent(outboxEventId);

        if (!retried) {
            return ResponseEntity.status(404).body(
                Map.of("message", "Outbox event not found or not eligible for retry")
            );
        }

        return ResponseEntity.ok(
            Map.of("message", "Outbox event successfully scheduled for retry")
        );
    }
}
