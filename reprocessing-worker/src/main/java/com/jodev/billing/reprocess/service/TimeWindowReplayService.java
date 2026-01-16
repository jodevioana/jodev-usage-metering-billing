package com.jodev.billing.reprocess.service;

import com.jodev.billing.reprocess.model.UsageEvent;
import com.jodev.billing.reprocess.config.ReprocessProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.OffsetAndTimestamp;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.stereotype.Service;

@Service
public class TimeWindowReplayService {

    private static final Logger log = LoggerFactory.getLogger(TimeWindowReplayService.class);

    private final ConsumerFactory<String, UsageEvent> consumerFactory;
    private final UsageEventRepublisher publisher;
    private final ReprocessProperties properties;
    private final Counter republishedCounter;
    private final int maxEmptyPolls;

    public TimeWindowReplayService(
            ConsumerFactory<String, UsageEvent> consumerFactory,
            UsageEventRepublisher publisher,
            ReprocessProperties properties,
            MeterRegistry meterRegistry,
            @Value("${metrics.usage.republished}") String metricName) {
        this.consumerFactory = consumerFactory;
        this.publisher = publisher;
        this.properties = properties;
        this.republishedCounter = meterRegistry.counter(metricName, "targetTopic", properties.targetTopic());
        this.maxEmptyPolls = Math.max(properties.replayMaxEmptyPolls(), 1);
    }

    public int replay(Instant fromInclusive, Instant toInclusive) {
        if (fromInclusive.isAfter(toInclusive)) {
            throw new IllegalArgumentException("from must be before to");
        }

        try (var consumer = createConsumer()) {
            var partitions = assignAllPartitions(consumer);
            seekToStart(consumer, partitions, fromInclusive);

            var endTimestamp = toInclusive.toEpochMilli();
            var emptyPolls = 0;
            var replayed = 0;

            while (emptyPolls < maxEmptyPolls) {
                var records = consumer.poll(Duration.ofSeconds(1));
                if (records.isEmpty()) {
                    emptyPolls++;
                    if (atEndOfTopic(consumer, partitions)) {
                        break;
                    }
                    continue;
                }
                emptyPolls = 0;

                for (ConsumerRecord<String, UsageEvent> record : records) {
                    if (record.timestamp() > endTimestamp) {
                        return replayed;
                    }
                    publisher.publish(record.value());
                    republishedCounter.increment();
                    replayed++;
                }
            }
            return replayed;
        }
    }

    private Consumer<String, UsageEvent> createConsumer() {
        return consumerFactory.createConsumer(
                "reprocess-window",
                "reprocess-window-" + UUID.randomUUID());
    }

    private List<TopicPartition> assignAllPartitions(Consumer<String, UsageEvent> consumer) {
        var partitions =
                consumer.partitionsFor(properties.sourceTopic()).stream()
                        .map(info -> new TopicPartition(info.topic(), info.partition()))
                        .toList();
        consumer.assign(partitions);
        return partitions;
    }

    private void seekToStart(
            Consumer<String, UsageEvent> consumer,
            List<TopicPartition> partitions,
            Instant fromInclusive) {
        var startTimestamp = fromInclusive.toEpochMilli();
        var timestamps =
                partitions.stream().collect(Collectors.toMap(tp -> tp, tp -> startTimestamp));
        Map<TopicPartition, OffsetAndTimestamp> offsets = consumer.offsetsForTimes(timestamps);
        var beginningOffsets = consumer.beginningOffsets(partitions);

        offsets.forEach(
                (partition, offsetAndTimestamp) -> {
                    if (offsetAndTimestamp != null) {
                        consumer.seek(partition, offsetAndTimestamp.offset());
                    } else {
                        var beginning = beginningOffsets.getOrDefault(partition, 0L);
                        consumer.seek(partition, beginning.longValue());
                    }
                });
    }

    private boolean atEndOfTopic(Consumer<String, UsageEvent> consumer, List<TopicPartition> partitions) {
        var endOffsets = consumer.endOffsets(partitions);
        return partitions.stream().allMatch(tp -> consumer.position(tp) >= endOffsets.get(tp));
    }
}
