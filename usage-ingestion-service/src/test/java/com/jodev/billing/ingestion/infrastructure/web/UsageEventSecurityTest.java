package com.jodev.billing.ingestion.infrastructure.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.jodev.billing.ingestion.config.SecurityConfig;
import com.jodev.billing.ingestion.config.SecurityProperties;
import com.jodev.billing.ingestion.service.UsageEventService;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;

@WebMvcTest(controllers = UsageEventController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties(SecurityProperties.class)
@TestPropertySource(properties = {"security.basic.username=testuser", "security.basic.password=testpass"})
class UsageEventSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UsageEventService usageEventService;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void rejectsRequestsWithoutBasicAuth() throws Exception {
        mockMvc.perform(post("/usage-events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleEvent())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acceptsRequestsWithValidBasicAuth() throws Exception {
        mockMvc.perform(post("/usage-events")
                        .with(httpBasic("testuser", "testpass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleEvent())))
                .andExpect(status().isAccepted());
    }

    private UsageEventRequest sampleEvent() {
        return new UsageEventRequest(
                "evt-auth-1",
                "cust-auth",
                "api_calls",
                BigDecimal.ONE,
                Instant.parse("2026-01-16T00:00:00Z"),
                "auth-test",
                1);
    }
}
