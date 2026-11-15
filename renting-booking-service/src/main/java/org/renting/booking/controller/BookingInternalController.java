package org.renting.booking.controller;

import lombok.RequiredArgsConstructor;
import org.renting.booking.domain.entity.BookingEntity;
import org.renting.booking.dto.booking.BookingResponse;
import org.renting.booking.mapper.BookingMapper;
import org.renting.booking.repository.BookingRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/internal/users/{userId}/bookings")
public class BookingInternalController {
    private final BookingRepository bookingRepository;
    private final BookingMapper bookingMapper;

    @GetMapping("/guest")
    @Transactional(readOnly = true)
    public List<BookingResponse> guestHistory(@PathVariable Long userId) {
        return bookingRepository.findByGuestId(userId).stream().map(bookingMapper::toResponse).toList();
    }

    @GetMapping("/owner")
    @Transactional(readOnly = true)
    public List<BookingResponse> ownerHistory(@PathVariable Long userId) {
        return bookingRepository.findByListingOwnerId(userId).stream().map(bookingMapper::toResponse).toList();
    }
}
