package com.jodev.billing.reprocess.infrastructure.api;

import com.jodev.billing.reprocess.model.UsageEvent;
import com.jodev.billing.reprocess.service.ReprocessService;
import com.jodev.billing.reprocess.service.TimeWindowReplayService;
import com.jodev.billing.reprocess.config.ReprocessProperties;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reprocess")
public class ReprocessController {

    private static final Logger log = LoggerFactory.getLogger(ReprocessController.class);
    private final ReprocessService reprocessService;
    private final TimeWindowReplayService timeWindowReplayService;
    private final ReprocessProperties properties;

    public ReprocessController(
            ReprocessService reprocessService,
            TimeWindowReplayService timeWindowReplayService,
            ReprocessProperties properties) {
        this.reprocessService = reprocessService;
        this.timeWindowReplayService = timeWindowReplayService;
        this.properties = properties;
    }

    @PostMapping("/batch")
    public ResponseEntity<String> reprocess(@RequestBody List<UsageEvent> events) {
        if (!properties.enablePublishing()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Reprocessing is disabled by configuration");
        }

        reprocessService.publish(events);
        log.info("Reprocessed {} events to topic {}", events.size(), properties.targetTopic());
        return ResponseEntity.accepted().body("Queued " + events.size() + " events");
    }

    @GetMapping("/window")
    public ResponseEntity<String> replayWindow(
            @RequestParam("from") Instant from, @RequestParam("to") Instant to) {
        if (from.isAfter(to)) {
            return ResponseEntity.badRequest().body("'from' must be before 'to'");
        }
        if (!properties.enablePublishing()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Reprocessing is disabled by configuration");
        }
        var replayed = timeWindowReplayService.replay(from, to);
        log.info(
                "Reprocessed {} events from {} to {} into {}",
                replayed,
                from,
                to,
                properties.targetTopic());
        return ResponseEntity.accepted()
                .body("Replayed %d events from %s to %s".formatted(replayed, from, to));
    }
}
