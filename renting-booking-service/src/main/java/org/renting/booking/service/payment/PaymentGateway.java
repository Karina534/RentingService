package org.renting.booking.service.payment;

import org.renting.booking.domain.entity.PaymentEntity;

public interface PaymentGateway {

    PaymentResult process(PaymentEntity payment);
}
