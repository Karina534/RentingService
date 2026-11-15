package org.renting.booking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.renting.booking.domain.entity.PaymentEntity;
import org.renting.booking.dto.payment.PaymentReceiptResponse;
import org.renting.booking.dto.payment.PaymentResponse;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "bookingId", source = "booking.id")
    PaymentResponse toResponse(PaymentEntity entity);

    @Mapping(target = "paymentId", source = "id")
    @Mapping(target = "bookingId", source = "booking.id")
    PaymentReceiptResponse toReceipt(PaymentEntity entity);
}
