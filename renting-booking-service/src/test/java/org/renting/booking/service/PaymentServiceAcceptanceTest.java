package org.renting.booking.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.renting.booking.domain.entity.BookingEntity;
import org.renting.booking.domain.entity.PaymentEntity;
import org.renting.booking.domain.enums.BookingStatus;
import org.renting.booking.domain.enums.PaymentMethod;
import org.renting.booking.domain.enums.PaymentStatus;
import org.renting.booking.dto.payment.CreatePaymentRequest;
import org.renting.booking.dto.payment.PaymentResponse;
import org.renting.booking.mapper.PaymentMapper;
import org.renting.booking.repository.PaymentRepository;
import org.renting.booking.service.payment.PaymentGateway;
import org.renting.booking.service.payment.PaymentResult;
import org.renting.common.config.AppProperties;
import org.renting.common.exception.BusinessException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceAcceptanceTest {
    @Mock PaymentRepository paymentRepository;
    @Mock BookingService bookingService;
    @Mock PaymentMapper paymentMapper;
    @Mock PaymentGateway paymentGateway;
    @Mock AppProperties appProperties;
    @InjectMocks PaymentService paymentService;

    @Test
    void pendingBookingCannotBePaid() {
        BookingEntity booking = booking(BookingStatus.PENDING);
        when(bookingService.findBooking(3L)).thenReturn(booking);

        assertThrows(BusinessException.class,
                () -> paymentService.createPayment(3L, 7L, request()));

        verify(paymentRepository, never()).save(any());
        verify(paymentGateway, never()).process(any());
    }

    @Test
    void successfulPaymentDoesNotChangeOwnerAcceptedBookingStatus() {
        BookingEntity booking = booking(BookingStatus.ACCEPTED);
        when(bookingService.findBooking(3L)).thenReturn(booking);
        when(paymentRepository.existsByBookingIdAndStatus(3L, PaymentStatus.NEW)).thenReturn(false);
        when(paymentRepository.existsByBookingIdAndStatus(3L, PaymentStatus.SUCCESS)).thenReturn(false);
        when(appProperties.getPayment()).thenReturn(new AppProperties.Payment());
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentGateway.process(any())).thenReturn(PaymentResult.builder()
                .status(PaymentStatus.SUCCESS).paymentSystemId("mock-payment").build());
        when(paymentMapper.toResponse(any())).thenReturn(PaymentResponse.builder().status(PaymentStatus.SUCCESS).build());

        PaymentResponse result = paymentService.createPayment(3L, 7L, request());

        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
        assertEquals(BookingStatus.ACCEPTED, booking.getStatus());
    }

    private BookingEntity booking(BookingStatus status) {
        return BookingEntity.builder().id(3L).guestId(7L).status(status)
                .totalAmount(new BigDecimal("100.00")).build();
    }

    private CreatePaymentRequest request() {
        CreatePaymentRequest request = new CreatePaymentRequest();
        request.setPaymentMethod(PaymentMethod.CARD);
        return request;
    }
}
