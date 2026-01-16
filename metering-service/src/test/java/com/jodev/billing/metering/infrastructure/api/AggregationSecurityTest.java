package com.jodev.billing.metering.infrastructure.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jodev.billing.metering.model.AggregatedUsage;
import com.jodev.billing.metering.config.SecurityConfig;
import com.jodev.billing.metering.service.AggregationService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AggregationController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "security.internal.token=test-token")
class AggregationSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AggregationService aggregationService;

    @Test
    void rejectsRequestsWithoutInternalToken() throws Exception {
        mockMvc.perform(get("/aggregates/cust-sec"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acceptsRequestsWithValidInternalToken() throws Exception {
        when(aggregationService.getAggregates(eq("cust-sec"), any(), any()))
                .thenReturn(List.of(sampleUsage()));

        mockMvc.perform(get("/aggregates/cust-sec").header("X-Internal-Token", "test-token"))
                .andExpect(status().isOk());
    }

    private AggregatedUsage sampleUsage() {
        return new AggregatedUsage(
                "cust-sec",
                "api_calls",
                LocalDate.parse("2026-01-16"),
                new BigDecimal("3"),
                Instant.parse("2026-01-16T10:15:30Z"),
                Instant.parse("2026-01-16T10:16:30Z"),
                Instant.parse("2026-01-16T10:16:30Z"));
    }
}
