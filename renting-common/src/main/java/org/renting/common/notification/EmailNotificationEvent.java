package org.renting.common.notification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record EmailNotificationEvent(
        UUID eventId,
        EmailNotificationType type,
        Long recipientUserId,
        String verificationToken,
        Long bookingId,
        Long listingId,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal amount,
        String bookingStatus
) {
    public static EmailNotificationEvent verification(Long userId, String token) {
        return new EmailNotificationEvent(UUID.randomUUID(), EmailNotificationType.EMAIL_VERIFICATION,
                userId, token, null, null, null, null, null, null);
    }

    public static EmailNotificationEvent booking(EmailNotificationType type, Long recipientUserId,
                                                  Long bookingId, Long listingId, LocalDate startDate,
                                                  LocalDate endDate, BigDecimal amount, String bookingStatus) {
        return new EmailNotificationEvent(UUID.randomUUID(), type, recipientUserId, null,
                bookingId, listingId, startDate, endDate, amount, bookingStatus);
    }
}
