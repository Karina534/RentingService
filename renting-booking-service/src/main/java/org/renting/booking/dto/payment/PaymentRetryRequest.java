package org.renting.booking.dto.payment;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.renting.booking.domain.enums.PaymentMethod;

@Data
public class PaymentRetryRequest {
    @NotNull
    private PaymentMethod paymentMethod;
}
