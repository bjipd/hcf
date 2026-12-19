package com.example.webhook.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import com.example.webhook.service.OutboxEventService;

@WebMvcTest(OutboxAdminController.class)
@AutoConfigureMockMvc(addFilters = false)
class OutboxAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OutboxEventService outboxEventService;

    @Test
void shouldReturnOkWhenEventIsSuccessfullyRetried() throws Exception {

    UUID outboxEventId = UUID.randomUUID();

    when(outboxEventService.retryExhaustedEvent(outboxEventId))
        .thenReturn(true);

    mockMvc.perform(
        post("/admin/outbox/{outboxEventId}/retry", outboxEventId)
    )
    .andExpect(status().isOk());
}

@Test
void shouldReturnNotFoundWhenEventCannotBeRetried() throws Exception {

    UUID outboxEventId = UUID.randomUUID();

    when(outboxEventService.retryExhaustedEvent(outboxEventId))
        .thenReturn(false);

    mockMvc.perform(
        post("/admin/outbox/{outboxEventId}/retry", outboxEventId)
    )
    .andExpect(status().isNotFound());
}

@Test
void shouldReturnBadRequestWhenOutboxEventIdIsInvalid() throws Exception {

    mockMvc.perform(
        post("/admin/outbox/{outboxEventId}/retry", "not-a-valid-uuid")
    )
    .andExpect(status().isBadRequest());
}
}