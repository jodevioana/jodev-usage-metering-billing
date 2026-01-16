package com.jodev.billing.ingestion.infrastructure.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.jodev.billing.ingestion.model.UsageEvent;
import com.jodev.billing.ingestion.persistence.OutboxEventEntity;
import com.jodev.billing.ingestion.service.OutboxPort;
import com.jodev.billing.ingestion.service.UsageEventService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class UsageEventControllerIntegrationTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final RecordingOutbox outboxPort = new RecordingOutbox();
    private final MockMvc mockMvc =
            MockMvcBuilders.standaloneSetup(new UsageEventController(new UsageEventService(outboxPort))).build();

    @Test
    void acceptsValidPayload() throws Exception {
        var payload =
                new UsageEventRequest(
                        "evt-it-1",
                        "cust-it",
                        "api_calls",
                        BigDecimal.ONE,
                        Instant.now(),
                        "test",
                        1);

        mockMvc.perform(
                        post("/usage-events")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isAccepted());
    }

    @Test
    void returnsAcceptedOnDuplicate() throws Exception {
        var payload =
                new UsageEventRequest(
                        "evt-it-dup",
                        "cust-it",
                        "api_calls",
                        BigDecimal.ONE,
                        Instant.now(),
                        "test",
                        1);

        mockMvc.perform(
                        post("/usage-events")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isAccepted());

        mockMvc.perform(
                        post("/usage-events")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isAccepted());
    }

    @Test
    void acceptsLateEvent() throws Exception {
        var payload =
                new UsageEventRequest(
                        "evt-it-late",
                        "cust-it",
                        "api_calls",
                        BigDecimal.ONE,
                        Instant.parse("2020-01-01T00:00:00Z"),
                        "test",
                        1);

        mockMvc.perform(
                        post("/usage-events")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isAccepted());
    }

    private static class RecordingOutbox implements OutboxPort {
        @Override
        public void enqueue(UsageEvent event) {}

        @Override
        public List<OutboxEventEntity> fetchUnpublished(int batchSize) {
            return Collections.emptyList();
        }

        @Override
        public void markPublished(OutboxEventEntity entity) {}
    }
}
