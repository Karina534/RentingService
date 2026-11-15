package org.renting.notification.service;

import org.renting.common.notification.EmailNotificationEvent;
import org.renting.common.notification.EmailNotificationType;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;

@Component
public class EmailMessageFactory {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public EmailMessage create(EmailNotificationEvent event) {
        if (event.type() == EmailNotificationType.EMAIL_VERIFICATION) {
            return new EmailMessage("Подтверждение адреса электронной почты",
                    "Для подтверждения адреса электронной почты отправьте POST-запрос на "
                            + "/api/v1/users/email/confirm с JSON-телом:\n\n"
                            + "{\"token\":\"" + event.verificationToken() + "\"}\n\n"
                            + "Не пересылайте это письмо: токен подтверждает владение почтовым адресом.");
        }

        String action = switch (event.type()) {
            case BOOKING_CREATED -> "создано";
            case BOOKING_ACCEPTED -> "принято владельцем";
            case BOOKING_CANCELED -> "отменено";
            case BOOKING_COMPLETED -> "завершено";
            case EMAIL_VERIFICATION -> throw new IllegalStateException("Unexpected verification event");
        };
        String subject = switch (event.type()) {
            case BOOKING_CREATED -> "Создано бронирование №" + event.bookingId();
            case BOOKING_ACCEPTED -> "Бронирование №" + event.bookingId() + " принято владельцем";
            case BOOKING_CANCELED -> "Бронирование №" + event.bookingId() + " отменено";
            case BOOKING_COMPLETED -> "Бронирование №" + event.bookingId() + " завершено";
            case EMAIL_VERIFICATION -> throw new IllegalStateException("Unexpected verification event");
        };
        String body = "Бронирование №" + event.bookingId() + " (объявление №" + event.listingId() + ") " + action + ".\n"
                + "Заезд: " + DATE_FORMAT.format(event.startDate()) + "\n"
                + "Выезд: " + DATE_FORMAT.format(event.endDate()) + "\n"
                + "Сумма: " + event.amount() + "\n"
                + "Статус: " + event.bookingStatus() + "\n";
        return new EmailMessage(subject, body);
    }

    public record EmailMessage(String subject, String body) { }
}
