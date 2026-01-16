package com.jodev.billing.invoice.infrastructure.client;

import com.jodev.billing.invoice.model.AggregatedUsage;
import com.jodev.billing.invoice.config.MeteringClientProperties;
import com.jodev.billing.invoice.service.AggregatedUsageFetcher;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class MeteringRestClient implements AggregatedUsageFetcher {

    private static final Logger log = LoggerFactory.getLogger(MeteringRestClient.class);

    private final RestClient restClient;
    private final MeteringClientProperties properties;

    public MeteringRestClient(RestClient.Builder builder, MeteringClientProperties properties) {
        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader("X-Internal-Token", properties.token())
                .build();
        this.properties = properties;
    }

    public List<AggregatedUsage> fetchAggregates(String customerId, LocalDate from, LocalDate to) {
        try {
            AggregatedUsage[] body =
                    restClient
                            .get()
                            .uri(
                                    uriBuilder ->
                                            uriBuilder
                                                    .path("/aggregates/{customerId}")
                                                    .queryParam("from", from)
                                                    .queryParam("to", to)
                                                    .build(customerId))
                            .retrieve()
                            .body(AggregatedUsage[].class);
            if (body == null) {
                return List.of();
            }
            return Arrays.asList(body);
        } catch (RestClientException ex) {
            log.warn(
                    "Could not fetch aggregates for customer {} from {}: {}",
                    customerId,
                    properties.baseUrl(),
                    ex.getMessage());
            return List.of();
        }
    }
}
