package org.renting.booking.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.renting.common.config.PublicApiDocumentation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.renting.booking.domain.enums.BookingStatus;
import org.renting.booking.dto.booking.BookingResponse;
import org.renting.booking.dto.booking.CreateBookingRequest;
import org.renting.common.dto.common.PageResponse;
import org.renting.common.security.SecurityUtils;
import org.renting.booking.service.BookingService;
import org.springframework.data.domain.Pageable;
import org.springdoc.core.annotations.ParameterObject;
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
    @ApiResponse(responseCode = "201", description = "Посуточное бронирование создано.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = PublicApiDocumentation.BUSINESS_ERROR)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public BookingResponse create(@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.create(SecurityUtils.currentUserId(), request);
    }

    @GetMapping
    @Operation(summary = "Список бронирований", description = "Возвращает бронирования текущего гостя с фильтром по статусу")
    @ApiResponse(responseCode = "200", description = "Страница бронирований текущего гостя.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    public PageResponse<BookingResponse> list(
            @RequestParam(required = false) BookingStatus status,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return bookingService.listForGuest(SecurityUtils.currentUserId(), status, pageable);
    }

    @GetMapping("/{bookingId}")
    @Operation(summary = "Детали бронирования", description = "Возвращает бронирование по идентификатору")
    @ApiResponse(responseCode = "200", description = "Данные бронирования.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public BookingResponse get(@PathVariable Long bookingId) {
        return bookingService.get(bookingId, SecurityUtils.currentUserId());
    }

    @PostMapping("/{bookingId}/accept")
    @Operation(summary = "Принять бронирование", description = "Владелец объявления принимает ожидающее бронирование")
    @ApiResponse(responseCode = "200", description = "Владелец принял бронирование.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    public BookingResponse accept(@PathVariable Long bookingId) {
        return bookingService.accept(bookingId, SecurityUtils.currentUserId());
    }

    @PostMapping("/{bookingId}/cancel")
    @Operation(summary = "Отменить бронирование", description = "Отменяет бронирование текущим пользователем")
    @ApiResponse(responseCode = "200", description = "Бронирование отменено.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    public BookingResponse cancel(@PathVariable Long bookingId) {
        return bookingService.cancel(bookingId, SecurityUtils.currentUserId());
    }

    @PostMapping("/{bookingId}/complete")
    @Operation(summary = "Завершить бронирование", description = "Помечает бронирование как завершённое")
    @ApiResponse(responseCode = "200", description = "Бронирование завершено.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    public BookingResponse complete(@PathVariable Long bookingId) {
        return bookingService.complete(bookingId, SecurityUtils.currentUserId());
    }
}
