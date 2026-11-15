package org.renting.common.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@RequiredArgsConstructor
public class NotificationOutboxRelay {
    private final JdbcTemplate jdbcTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${notifications.outbox.source}")
    private String source;

    @Value("${notifications.kafka.topic:email-notifications}")
    private String topic;

    @Scheduled(fixedDelayString = "${notifications.outbox.poll-interval-ms:1000}")
    @Transactional
    public void publishPending() {
        List<OutboxRow> events = jdbcTemplate.query("""
                SELECT event_id::text, payload::text
                FROM notification_outbox
                WHERE source_service = ? AND published_at IS NULL AND next_attempt_at <= CURRENT_TIMESTAMP
                ORDER BY created_at
                LIMIT 20
                FOR UPDATE SKIP LOCKED
                """, (rs, rowNum) -> new OutboxRow(rs.getString("event_id"), rs.getString("payload")), source);

        for (OutboxRow event : events) {
            try {
                kafkaTemplate.send(topic, event.eventId(), event.payload()).get(10, TimeUnit.SECONDS);
                jdbcTemplate.update("""
                        UPDATE notification_outbox
                        SET published_at = CURRENT_TIMESTAMP, payload = '{}'::jsonb,
                            publish_attempts = publish_attempts + 1, last_error = NULL
                        WHERE event_id = CAST(? AS uuid)
                        """, event.eventId());
            } catch (Exception exception) {
                if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
                jdbcTemplate.update("""
                        UPDATE notification_outbox
                        SET publish_attempts = publish_attempts + 1, last_error = ?,
                            next_attempt_at = CURRENT_TIMESTAMP + INTERVAL '5 seconds'
                        WHERE event_id = CAST(? AS uuid)
                        """, exception.getClass().getSimpleName(), event.eventId());
                log.warn("Could not publish email event id={} source={}: {}",
                        event.eventId(), source, exception.getClass().getSimpleName());
                break;
            }
        }
    }

    private record OutboxRow(String eventId, String payload) { }
}
