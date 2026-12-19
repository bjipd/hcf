
package com.example.webhook.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.example.webhook.repository.OutboxEventRepository;

class OutboxEventServiceTest {

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private OutboxEventService outboxEventService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        outboxEventService = new OutboxEventService(outboxEventRepository);
    }

    @Test
    void shouldRetryExhaustedEvent() {
        UUID outboxEventId = UUID.randomUUID();

        when(outboxEventRepository.retryExhaustedEvent(outboxEventId))
            .thenReturn(true);

        boolean retried = outboxEventService.retryExhaustedEvent(outboxEventId);

        assertTrue(retried);
        verify(outboxEventRepository).retryExhaustedEvent(outboxEventId);
    }

    @Test
    void shouldReturnFalseWhenEventCannotBeRetried() {
        UUID outboxEventId = UUID.randomUUID();

        when(outboxEventRepository.retryExhaustedEvent(outboxEventId))
            .thenReturn(false);

        boolean retried = outboxEventService.retryExhaustedEvent(outboxEventId);

        assertFalse(retried);
        verify(outboxEventRepository).retryExhaustedEvent(outboxEventId);
    }
}
