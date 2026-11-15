package org.renting.booking.service.payment;

import lombok.Builder;
import lombok.Value;
import org.renting.booking.domain.enums.PaymentStatus;

@Value
@Builder
public class PaymentResult {
    PaymentStatus status;
    String paymentSystemId;
    String failureReason;
}
