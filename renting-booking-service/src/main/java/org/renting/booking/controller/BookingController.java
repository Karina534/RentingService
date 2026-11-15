package org.renting.booking.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.renting.booking.domain.enums.BookingStatus;
import org.renting.booking.dto.booking.BookingResponse;
import org.renting.booking.dto.booking.CreateBookingRequest;
import org.renting.common.dto.common.PageResponse;
import org.renting.common.security.SecurityUtils;
import org.renting.booking.service.BookingService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/bookings")
@Tag(name = "Bookings", description = "Бронирования жилья")
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать бронирование", description = "Создаёт новое бронирование для выбранного объявления")
    public BookingResponse create(@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.create(SecurityUtils.currentUserId(), request);
    }

    @GetMapping
    @Operation(summary = "Список бронирований", description = "Возвращает бронирования текущего гостя с фильтром по статусу")
    public PageResponse<BookingResponse> list(
            @RequestParam(required = false) BookingStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return bookingService.listForGuest(SecurityUtils.currentUserId(), status, pageable);
    }

    @GetMapping("/{bookingId}")
    @Operation(summary = "Детали бронирования", description = "Возвращает бронирование по идентификатору")
    public BookingResponse get(@PathVariable Long bookingId) {
        return bookingService.get(bookingId, SecurityUtils.currentUserId());
    }

    @PostMapping("/{bookingId}/accept")
    @Operation(summary = "Принять бронирование", description = "Владелец объявления принимает ожидающее бронирование")
    public BookingResponse accept(@PathVariable Long bookingId) {
        return bookingService.accept(bookingId, SecurityUtils.currentUserId());
    }

    @PostMapping("/{bookingId}/cancel")
    @Operation(summary = "Отменить бронирование", description = "Отменяет бронирование текущим пользователем")
    public BookingResponse cancel(@PathVariable Long bookingId) {
        return bookingService.cancel(bookingId, SecurityUtils.currentUserId());
    }

    @PostMapping("/{bookingId}/complete")
    @Operation(summary = "Завершить бронирование", description = "Помечает бронирование как завершённое")
    public BookingResponse complete(@PathVariable Long bookingId) {
        return bookingService.complete(bookingId, SecurityUtils.currentUserId());
    }
}
