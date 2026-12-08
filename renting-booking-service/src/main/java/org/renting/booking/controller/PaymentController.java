package org.renting.booking.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.renting.common.config.PublicApiDocumentation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.renting.booking.domain.enums.PaymentStatus;
import org.renting.common.dto.common.PageResponse;
import org.renting.booking.dto.payment.*;
import org.renting.common.security.SecurityUtils;
import org.renting.booking.service.PaymentService;
import org.springframework.data.domain.Pageable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "Payments", description = "Оплаты и чеки")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/bookings/{bookingId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать оплату", description = "Инициирует оплату по бронированию и обрабатывает её через mock gateway")
    @ApiResponse(responseCode = "201", description = "Создана попытка оплаты. Её результат указан в поле status.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = PublicApiDocumentation.BUSINESS_ERROR)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public PaymentResponse createPayment(
            @PathVariable Long bookingId,
            @Valid @RequestBody CreatePaymentRequest request) {
        return paymentService.createPayment(bookingId, SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/bookings/{bookingId}/payments")
    @Operation(summary = "Список оплат", description = "Возвращает оплаты по бронированию с фильтром по статусу")
    @ApiResponse(responseCode = "200", description = "Страница оплат по бронированию.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public PageResponse<PaymentResponse> listPayments(
            @PathVariable Long bookingId,
            @RequestParam(required = false) PaymentStatus status,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return paymentService.listByBooking(bookingId, SecurityUtils.currentUserId(), status, pageable);
    }

    @GetMapping("/payments/{paymentId}")
    @Operation(summary = "Детали оплаты", description = "Возвращает информацию об оплате по идентификатору")
    @ApiResponse(responseCode = "200", description = "Данные попытки оплаты.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public PaymentResponse getPayment(@PathVariable Long paymentId) {
        return paymentService.getPayment(paymentId, SecurityUtils.currentUserId());
    }

    @PostMapping("/payments/{paymentId}/retry")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Повторить оплату", description = "Создаёт новую попытку оплаты после ошибки или отмены")
    @ApiResponse(responseCode = "201", description = "Создана новая попытка оплаты.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = PublicApiDocumentation.BUSINESS_ERROR)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public PaymentResponse retry(
            @PathVariable Long paymentId,
            @Valid @RequestBody PaymentRetryRequest request) {
        return paymentService.retry(paymentId, SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/payments/{paymentId}/receipt")
    @Operation(summary = "Получить чек", description = "Возвращает чек только для успешной оплаты")
    @ApiResponse(responseCode = "200", description = "Чек успешной оплаты.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = PublicApiDocumentation.BUSINESS_ERROR)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public PaymentReceiptResponse getReceipt(@PathVariable Long paymentId) {
        return paymentService.getReceipt(paymentId, SecurityUtils.currentUserId());
    }
}
