package org.renting.booking.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.renting.booking.client.ListingClient;
import org.renting.booking.client.ListingSnapshot;
import org.renting.booking.domain.entity.BookingEntity;
import org.renting.booking.domain.enums.BookingStatus;
import org.renting.booking.domain.enums.RentMode;
import org.renting.booking.dto.booking.BookingResponse;
import org.renting.booking.dto.booking.CreateBookingRequest;
import org.renting.booking.mapper.BookingMapper;
import org.renting.booking.repository.BookingRepository;
import org.renting.common.exception.ForbiddenException;
import org.renting.common.notification.EmailNotificationEvent;
import org.renting.common.notification.EmailNotificationType;
import org.renting.common.notification.NotificationOutboxService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceNotificationTest {
    @Mock BookingRepository bookingRepository;
    @Mock ListingClient listingClient;
    @Mock BookingMapper bookingMapper;
    @Mock NotificationOutboxService notificationOutboxService;
    @InjectMocks BookingService bookingService;

    @Test
    void ownerAcceptanceChangesStatusAndQueuesOneEmailForGuest() {
        BookingEntity booking = pendingBooking();
        when(bookingRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(booking));
        when(listingClient.getSnapshot(12L)).thenReturn(snapshot(7L));
        when(bookingRepository.save(booking)).thenReturn(booking);
        when(bookingMapper.toResponse(booking)).thenReturn(BookingResponse.builder().id(41L).status(BookingStatus.ACCEPTED).build());

        BookingResponse response = bookingService.accept(41L, 7L);

        assertEquals(BookingStatus.ACCEPTED, response.getStatus());
        ArgumentCaptor<EmailNotificationEvent> event = ArgumentCaptor.forClass(EmailNotificationEvent.class);
        verify(notificationOutboxService).enqueue(eq("booking-service"), event.capture());
        assertEquals(EmailNotificationType.BOOKING_ACCEPTED, event.getValue().type());
        assertEquals(9L, event.getValue().recipientUserId());
        assertEquals(41L, event.getValue().bookingId());
    }

    @Test
    void bookingCreationQueuesEmailForListingOwner() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 4);
        when(listingClient.getSnapshot(12L)).thenReturn(snapshot(7L));
        when(bookingRepository.existsOverlappingBooking(eq(12L), eq(start), eq(end), any())).thenReturn(false);
        when(bookingRepository.save(any(BookingEntity.class))).thenAnswer(invocation -> {
            BookingEntity saved = invocation.getArgument(0);
            saved.setId(41L);
            return saved;
        });
        when(bookingMapper.toResponse(any(BookingEntity.class))).thenReturn(BookingResponse.builder().id(41L).build());
        CreateBookingRequest request = new CreateBookingRequest();
        request.setListingId(12L);
        request.setStartDate(start);
        request.setEndDate(end);

        bookingService.create(9L, request);

        ArgumentCaptor<EmailNotificationEvent> event = ArgumentCaptor.forClass(EmailNotificationEvent.class);
        verify(notificationOutboxService).enqueue(eq("booking-service"), event.capture());
        assertEquals(EmailNotificationType.BOOKING_CREATED, event.getValue().type());
        assertEquals(7L, event.getValue().recipientUserId());
        assertEquals(new BigDecimal("300.00"), event.getValue().amount());
    }

    @Test
    void nonOwnerCannotAcceptAndDoesNotQueueEmail() {
        BookingEntity booking = pendingBooking();
        when(bookingRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(booking));
        when(listingClient.getSnapshot(12L)).thenReturn(snapshot(7L));

        assertThrows(ForbiddenException.class, () -> bookingService.accept(41L, 9L));

        verify(bookingRepository, never()).save(any());
        verify(notificationOutboxService, never()).enqueue(any(), any());
    }

    @Test
    void cancellationQueuesOneEventForEachParticipant() {
        BookingEntity booking = pendingBooking();
        when(bookingRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(booking));
        when(listingClient.getSnapshot(12L)).thenReturn(snapshot(7L), snapshot(7L));
        when(bookingRepository.save(booking)).thenReturn(booking);
        when(bookingMapper.toResponse(booking)).thenReturn(BookingResponse.builder().id(41L).status(BookingStatus.CANCELED).build());

        bookingService.cancel(41L, 9L);

        ArgumentCaptor<EmailNotificationEvent> events = ArgumentCaptor.forClass(EmailNotificationEvent.class);
        verify(notificationOutboxService, org.mockito.Mockito.times(2)).enqueue(eq("booking-service"), events.capture());
        assertEquals(List.of(9L, 7L), events.getAllValues().stream().map(EmailNotificationEvent::recipientUserId).toList());
        assertEquals(EmailNotificationType.BOOKING_CANCELED, events.getAllValues().get(0).type());
        assertEquals(EmailNotificationType.BOOKING_CANCELED, events.getAllValues().get(1).type());
    }

    @Test
    void alreadyAcceptedBookingCannotBeAcceptedAgain() {
        BookingEntity booking = pendingBooking();
        booking.setStatus(BookingStatus.ACCEPTED);
        when(bookingRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(booking));
        when(listingClient.getSnapshot(12L)).thenReturn(snapshot(7L));

        assertThrows(org.renting.common.exception.ConflictException.class,
                () -> bookingService.accept(41L, 7L));

        verify(bookingRepository, never()).save(any());
        verify(notificationOutboxService, never()).enqueue(any(), any());
    }

    private BookingEntity pendingBooking() {
        return BookingEntity.builder()
                .id(41L).listingId(12L).guestId(9L).status(BookingStatus.PENDING)
                .startDate(LocalDate.of(2026, 12, 1)).endDate(LocalDate.of(2026, 12, 4))
                .pricePerNightSnapshot(new BigDecimal("100.00")).totalAmount(new BigDecimal("300.00"))
                .build();
    }

    private ListingSnapshot snapshot(Long ownerId) {
        return new ListingSnapshot(12L, ownerId, RentMode.DAILY, true,
                new BigDecimal("100.00"), 1, 30);
    }
}
