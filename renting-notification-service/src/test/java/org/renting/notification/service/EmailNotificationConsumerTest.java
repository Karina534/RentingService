package org.renting.notification.service;

import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.renting.common.notification.EmailNotificationEvent;
import org.renting.common.notification.EmailNotificationType;
import org.renting.notification.client.UserNotificationAddressClient;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmailNotificationConsumerTest {
    private final JsonMapper jsonMapper = JsonMapper.builder().findAndAddModules().build();
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final UserNotificationAddressClient addressClient = mock(UserNotificationAddressClient.class);
    private final EmailMessageFactory messageFactory = new EmailMessageFactory();
    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final EmailNotificationConsumer consumer = new EmailNotificationConsumer(
            jsonMapper, jdbcTemplate, addressClient, messageFactory, mailSender);

    @Test
    void duplicateEventIdDoesNotSendSecondEmail() throws Exception {
        EmailNotificationEvent event = EmailNotificationEvent.booking(
                EmailNotificationType.BOOKING_CREATED, 5L, 31L, 22L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3),
                new java.math.BigDecimal("200.00"), "PENDING");
        when(jdbcTemplate.update(any(String.class), any(Object[].class))).thenReturn(0);

        consumer.consume(jsonMapper.writeValueAsString(event));

        verify(addressClient, never()).getEmail(any());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void firstDeliverySendsOneEmail() throws Exception {
        EmailNotificationEvent event = EmailNotificationEvent.booking(
                EmailNotificationType.BOOKING_CREATED, 5L, 31L, 22L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3),
                new java.math.BigDecimal("200.00"), "PENDING");
        when(jdbcTemplate.update(any(String.class), any(Object[].class))).thenReturn(1);
        when(addressClient.getEmail(5L)).thenReturn("owner@example.com");

        consumer.consume(jsonMapper.writeValueAsString(event));

        verify(addressClient).getEmail(5L);
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void verificationEmailIncludesExistingConfirmationEndpoint() {
        EmailNotificationEvent event = EmailNotificationEvent.verification(5L, "secret-token");

        EmailMessageFactory.EmailMessage message = messageFactory.create(event);

        org.junit.jupiter.api.Assertions.assertTrue(message.body().contains("/api/v1/users/email/confirm"));
        org.junit.jupiter.api.Assertions.assertTrue(message.body().contains("secret-token"));
    }
}
