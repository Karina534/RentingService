package org.renting.booking.service;

import lombok.RequiredArgsConstructor;
import org.renting.booking.client.ListingClient;
import org.renting.booking.client.ListingSnapshot;
import org.renting.booking.domain.entity.BookingEntity;
import org.renting.booking.domain.enums.BookingStatus;
import org.renting.booking.domain.enums.RentMode;
import org.renting.booking.dto.booking.BookingResponse;
import org.renting.booking.dto.booking.CreateBookingRequest;
import org.renting.booking.mapper.BookingMapper;
import org.renting.booking.repository.BookingRepository;
import org.renting.common.dto.common.PageResponse;
import org.renting.common.exception.BusinessException;
import org.renting.common.exception.ConflictException;
import org.renting.common.exception.ForbiddenException;
import org.renting.common.exception.NotFoundException;
import org.renting.common.notification.EmailNotificationEvent;
import org.renting.common.notification.EmailNotificationType;
import org.renting.common.notification.NotificationOutboxService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingService {
    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.copyOf(EnumSet.of(BookingStatus.PENDING, BookingStatus.ACCEPTED));

    private final BookingRepository bookingRepository;
    private final ListingClient listingClient;
    private final BookingMapper bookingMapper;
    private final NotificationOutboxService notificationOutboxService;

    @Transactional
    public BookingResponse create(Long guestId, CreateBookingRequest request) {
        ListingSnapshot listing = listingClient.getSnapshot(request.getListingId());
        if (listing.rentMode() != RentMode.DAILY) throw new BusinessException("Bookings are only allowed for DAILY listings");
        if (!listing.active()) throw new BusinessException("Listing is not active");
        if (guestId.equals(listing.ownerId())) throw new BusinessException("Cannot book your own listing");
        if (!request.getEndDate().isAfter(request.getStartDate())) throw new BusinessException("endDate must be after startDate");
        if (listing.pricePerNight() == null) throw new BusinessException("Listing has no daily pricing configured");
        long nights = request.getEndDate().toEpochDay() - request.getStartDate().toEpochDay();
        if (listing.minNights() != null && nights < listing.minNights()) throw new BusinessException("Minimum nights requirement not met");
        if (listing.maxNights() != null && nights > listing.maxNights()) throw new BusinessException("Maximum nights exceeded");
        if (bookingRepository.existsOverlappingBooking(
            listing.id(), request.getStartDate(), request.getEndDate(), ACTIVE_STATUSES)
        ) {
            throw new ConflictException("Dates overlap with an existing booking");
        }

        BigDecimal total = listing.pricePerNight().multiply(BigDecimal.valueOf(nights));
        BookingEntity booking = BookingEntity.builder()
                .listingId(listing.id()).guestId(guestId).status(BookingStatus.PENDING)
                .startDate(request.getStartDate()).endDate(request.getEndDate())
                .pricePerNightSnapshot(listing.pricePerNight()).totalAmount(total).build();
        BookingEntity saved = bookingRepository.save(booking);
        enqueueNotification(EmailNotificationType.BOOKING_CREATED, listing.ownerId(), saved);
        return bookingMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> listForGuest(Long guestId, BookingStatus status, Pageable pageable) {
        Page<BookingEntity> page = status == null ? bookingRepository.findByGuestId(guestId, pageable)
                : bookingRepository.findByGuestIdAndStatus(guestId, status, pageable);
        return PageResponse.from(page, page.map(bookingMapper::toResponse).getContent());
    }

    @Transactional(readOnly = true)
    public BookingResponse get(Long bookingId, Long userId) {
        BookingEntity booking = findBooking(bookingId);
        assertGuestOrOwner(booking, userId);
        return bookingMapper.toResponse(booking);
    }

    @Transactional
    public BookingResponse cancel(Long bookingId, Long userId) {
        BookingEntity booking = findBookingForUpdate(bookingId);
        assertGuestOrOwner(booking, userId);
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.ACCEPTED)
            throw new ConflictException("Booking cannot be canceled in current status");
        booking.setStatus(BookingStatus.CANCELED);
        BookingEntity saved = bookingRepository.save(booking);
        Long ownerId = listingClient.getSnapshot(booking.getListingId()).ownerId();
        enqueueNotification(EmailNotificationType.BOOKING_CANCELED, booking.getGuestId(), saved);
        enqueueNotification(EmailNotificationType.BOOKING_CANCELED, ownerId, saved);
        return bookingMapper.toResponse(saved);
    }

    @Transactional
    public BookingResponse complete(Long bookingId, Long userId) {
        BookingEntity booking = findBookingForUpdate(bookingId);
        assertGuestOrOwner(booking, userId);
        if (booking.getStatus() != BookingStatus.ACCEPTED) throw new ConflictException("Only accepted bookings can be completed");
        if (LocalDate.now().isBefore(booking.getEndDate())) throw new ConflictException("Booking can be completed only on or after checkout date");
        booking.setStatus(BookingStatus.COMPLETED);
        BookingEntity saved = bookingRepository.save(booking);
        Long ownerId = listingClient.getSnapshot(booking.getListingId()).ownerId();
        enqueueNotification(EmailNotificationType.BOOKING_COMPLETED, booking.getGuestId(), saved);
        enqueueNotification(EmailNotificationType.BOOKING_COMPLETED, ownerId, saved);
        return bookingMapper.toResponse(saved);
    }

    @Transactional
    public BookingResponse accept(Long bookingId, Long userId) {
        BookingEntity booking = findBookingForUpdate(bookingId);
        Long ownerId = listingClient.getSnapshot(booking.getListingId()).ownerId();
        if (ownerId == null || !ownerId.equals(userId)) {
            throw new ForbiddenException("Only the listing owner can accept this booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ConflictException("Only pending bookings can be accepted");
        }
        booking.setStatus(BookingStatus.ACCEPTED);
        BookingEntity saved = bookingRepository.save(booking);
        enqueueNotification(EmailNotificationType.BOOKING_ACCEPTED, booking.getGuestId(), saved);
        return bookingMapper.toResponse(saved);
    }

    public BookingEntity findBooking(Long bookingId) {
        return bookingRepository.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking not found"));
    }

    private BookingEntity findBookingForUpdate(Long bookingId) {
        return bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking not found"));
    }

    public void assertGuestOrOwner(BookingEntity booking, Long userId) {
        boolean guest = booking.getGuestId().equals(userId);
        Long ownerId = listingClient.getSnapshot(booking.getListingId()).ownerId();
        boolean owner = ownerId != null && ownerId.equals(userId);
        if (!guest && !owner) throw new ForbiddenException("Access denied to this booking");
    }

    private void enqueueNotification(EmailNotificationType type, Long recipientUserId, BookingEntity booking) {
        if (recipientUserId == null) return;
        EmailNotificationEvent event = EmailNotificationEvent.booking(type, recipientUserId,
                booking.getId(), booking.getListingId(), booking.getStartDate(), booking.getEndDate(),
                booking.getTotalAmount(), booking.getStatus().name());
        notificationOutboxService.enqueue("booking-service", event);
    }
}
