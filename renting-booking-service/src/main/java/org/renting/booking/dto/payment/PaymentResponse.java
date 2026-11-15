package org.renting.booking.dto.payment;

import lombok.Builder;
import lombok.Value;
import org.renting.booking.domain.enums.PaymentMethod;
import org.renting.booking.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Value
@Builder
public class PaymentResponse {
    Long id;
    Long bookingId;
    String paymentSystemId;
    BigDecimal amount;
    BigDecimal commission;
    PaymentStatus status;
    PaymentMethod paymentMethod;
    String failureReason;
    Instant createdAt;
    Instant paidAt;
}
