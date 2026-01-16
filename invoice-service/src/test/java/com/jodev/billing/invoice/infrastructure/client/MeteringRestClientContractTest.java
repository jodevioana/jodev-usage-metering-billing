package com.jodev.billing.invoice.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.jodev.billing.invoice.model.AggregatedUsage;
import com.jodev.billing.invoice.config.MeteringClientProperties;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;

class MeteringRestClientContractTest {

    @Test
    void parsesAggregatesFromMeteringService() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://metering.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(
                        MockRestRequestMatchers.requestTo(
                                "http://metering.test/aggregates/cust_123?from=2026-01-01&to=2026-01-31"))
                .andRespond(
                        MockRestResponseCreators.withSuccess(
                                """
                                [
                                  {
                                    "customerId": "cust_123",
                                    "metric": "api_calls",
                                    "totalQuantity": 5,
                                    "windowStart": "2026-01-07T10:15:30Z",
                                    "windowEnd": "2026-01-07T10:16:30Z",
                                    "lastEventAt": "2026-01-07T10:16:30Z"
                                  }
                                ]
                                """,
                                MediaType.APPLICATION_JSON));

        MeteringClientProperties props =
                new MeteringClientProperties("http://metering.test", "internal-secret");
        MeteringRestClient client = new MeteringRestClient(builder, props);

        var aggregates =
                client.fetchAggregates(
                        "cust_123", LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-31"));

        assertThat(aggregates).hasSize(1);
        AggregatedUsage usage = aggregates.get(0);
        assertThat(usage.customerId()).isEqualTo("cust_123");
        assertThat(usage.metric()).isEqualTo("api_calls");
        assertThat(usage.totalQuantity().intValue()).isEqualTo(5);

        server.verify();
    }
}
