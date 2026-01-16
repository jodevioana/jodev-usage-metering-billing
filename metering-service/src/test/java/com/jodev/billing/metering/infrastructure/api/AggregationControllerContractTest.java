package com.jodev.billing.metering.infrastructure.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jodev.billing.metering.model.AggregatedUsage;
import com.jodev.billing.metering.service.AggregationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AggregationControllerContractTest {

    private MockMvc mockMvc;
    private final FakeAggregationService fakeAggregationService = new FakeAggregationService();

    @BeforeEach
    void setup() {
        AggregationController controller = new AggregationController(fakeAggregationService);
        ObjectMapper mapper =
                new ObjectMapper()
                        .registerModule(new JavaTimeModule())
                        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.mockMvc =
                MockMvcBuilders.standaloneSetup(controller)
                        .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
                        .build();
    }

    @Test
    void exposesAggregateShape() throws Exception {
        var usage =
                new AggregatedUsage(
                        "cust_123",
                        "api_calls",
                        LocalDate.parse("2026-01-07"),
                        new BigDecimal("3"),
                        Instant.parse("2026-01-07T10:15:30Z"),
                        Instant.parse("2026-01-07T10:16:30Z"),
                        Instant.parse("2026-01-07T10:16:30Z"));
        fakeAggregationService.setAggregates(List.of(usage));

        mockMvc.perform(get("/aggregates/cust_123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value("cust_123"))
                .andExpect(jsonPath("$[0].metric").value("api_calls"))
                .andExpect(jsonPath("$[0].totalQuantity").value(3))
                .andExpect(jsonPath("$[0].windowStart").value("2026-01-07T10:15:30Z"))
                .andExpect(jsonPath("$[0].windowEnd").value("2026-01-07T10:16:30Z"))
                .andExpect(jsonPath("$[0].lastEventAt").value("2026-01-07T10:16:30Z"));
    }

    static class FakeAggregationService extends AggregationService {
        private List<AggregatedUsage> aggregates = List.of();

        FakeAggregationService() {
            super(null);
        }

        void setAggregates(List<AggregatedUsage> aggregates) {
            this.aggregates = aggregates;
        }

        @Override
        public List<AggregatedUsage> getAggregates(String customerId, LocalDate from, LocalDate to) {
            return aggregates.stream()
                    .filter(a -> a.customerId().equals(customerId))
                    .filter(a -> !a.eventDate().isBefore(from) && !a.eventDate().isAfter(to))
                    .toList();
        }
    }
}
