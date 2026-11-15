package org.renting.common.notification;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;

@RequiredArgsConstructor
public class NotificationOutboxService {
    private final JdbcTemplate jdbcTemplate;
    private final JsonMapper jsonMapper;

    public void enqueue(String sourceService, EmailNotificationEvent event) {
        try {
            String payload = jsonMapper.writeValueAsString(event);
            jdbcTemplate.update("""
                    INSERT INTO notification_outbox (event_id, source_service, event_type, payload)
                    VALUES (?, ?, ?, CAST(? AS jsonb))
                    """, event.eventId(), sourceService, event.type().name(), payload);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize email notification event");
        }
    }
}
