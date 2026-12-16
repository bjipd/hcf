
package com.example.webhook.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.example.webhook.repository.OutboxEventRepository;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = "webhook.secret=test-secret")
class WebhookEventServiceTest {

    @Autowired
    private WebhookEventService webhookEventService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private OutboxEventRepository outboxEventRepository;

    
@Test
void shouldRollbackWebhookEventWhenOutboxCreationFails() {

    // Arrange: Make outbox creation fail.
    when(outboxEventRepository.save(any()))
        .thenThrow(new RuntimeException("Simulated outbox failure"));

    // Act and Assert: The service should throw an exception.
    assertThrows(
        RuntimeException.class,
        () -> webhookEventService.recordEventAndCreateOutbox(createTestEvent())
    );


int eventCount = jdbcTemplate.queryForObject(
    """
    SELECT COUNT(*)
    FROM webhook_events
    WHERE event_id = ?
    """,
    Integer.class,
    "evt_test_rollback_001"
);

org.junit.jupiter.api.Assertions.assertEquals(0, eventCount);

}

    
private com.example.webhook.model.WebhookEvent createTestEvent() {

    return new com.example.webhook.model.WebhookEvent(
        java.util.UUID.randomUUID(),
        "PAYSTACK",
        "evt_test_rollback_001",
        "charge.success",
        "{\"event\":\"charge.success\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8),
        java.time.Instant.now().getEpochSecond(),
        true,
        "RECEIVED",
        java.time.Instant.now().getEpochSecond(),
        null,
        null
    );
}


}
