package org.renting.notification.service;

import tools.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.renting.common.notification.EmailNotificationEvent;
import org.renting.notification.client.UserNotificationAddressClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotificationConsumer {
    private final JsonMapper jsonMapper;
    private final JdbcTemplate jdbcTemplate;
    private final UserNotificationAddressClient addressClient;
    private final EmailMessageFactory messageFactory;
    private final JavaMailSender mailSender;

    @Value("${app.mail.from-address:renting-service@localhost}")
    private String fromAddress;

    @KafkaListener(topics = "${notifications.kafka.topic:email-notifications}",
            groupId = "${spring.kafka.consumer.group-id:notification-service}")
    @Transactional
    public void consume(String payload) {
        EmailNotificationEvent event;
        try {
            event = jsonMapper.readValue(payload, EmailNotificationEvent.class);
        } catch (Exception exception) {
            throw new NonRetryableNotificationException("Could not deserialize email notification event");
        }
        validate(event);

        int inserted = jdbcTemplate.update("""
                INSERT INTO notification_inbox (event_id) VALUES (?)
                ON CONFLICT (event_id) DO NOTHING
                """, event.eventId());
        if (inserted == 0) {
            log.info("Skipping duplicate email event id={}", event.eventId());
            return;
        }

        String recipient = addressClient.getEmail(event.recipientUserId());
        EmailMessageFactory.EmailMessage content = messageFactory.create(event);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject(content.subject());
        message.setText(content.body());
        mailSender.send(message);
        log.info("Sent email notification id={} type={}", event.eventId(), event.type());
    }

    private void validate(EmailNotificationEvent event) {
        if (event.eventId() == null || event.type() == null || event.recipientUserId() == null) {
            throw new NonRetryableNotificationException("Email notification is missing its event ID, type, or recipient");
        }
        if (event.type() == org.renting.common.notification.EmailNotificationType.EMAIL_VERIFICATION) {
            if (event.verificationToken() == null || event.verificationToken().isBlank()) {
                throw new NonRetryableNotificationException("Verification notification has no token");
            }
            return;
        }
        if (event.bookingId() == null || event.listingId() == null || event.startDate() == null
                || event.endDate() == null || event.amount() == null || event.bookingStatus() == null) {
            throw new NonRetryableNotificationException("Booking notification is missing required booking details");
        }
    }
}
