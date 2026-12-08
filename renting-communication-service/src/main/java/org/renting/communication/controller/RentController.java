package org.renting.communication.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.renting.common.config.PublicApiDocumentation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.renting.communication.domain.enums.RentStatus;
import org.renting.common.dto.common.PageResponse;
import org.renting.communication.dto.rent.CreateRentRequest;
import org.renting.communication.dto.rent.RentResponse;
import org.renting.communication.dto.rent.UpdateRentRequest;
import org.renting.common.security.SecurityUtils;
import org.renting.communication.service.RentService;
import org.springframework.data.domain.Pageable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/rents")
@Tag(name = "Rents", description = "Заявки на аренду")
public class RentController {

    private final RentService rentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать заявку", description = "Создаёт заявку на аренду для monthly-объявления")
    @ApiResponse(responseCode = "201", description = "Заявка на длительную аренду создана.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = PublicApiDocumentation.BUSINESS_ERROR)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public RentResponse create(@Valid @RequestBody CreateRentRequest request) {
        return rentService.create(SecurityUtils.currentUserId(), request);
    }

    @GetMapping
    @Operation(summary = "Список заявок", description = "Возвращает заявки текущего пользователя с фильтром по статусу")
    @ApiResponse(responseCode = "200", description = "Страница заявок текущего гостя.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    public PageResponse<RentResponse> list(
            @RequestParam(required = false) RentStatus status,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return rentService.list(SecurityUtils.currentUserId(), status, pageable);
    }

    @GetMapping("/{rentId}")
    @Operation(summary = "Детали заявки", description = "Возвращает заявку по идентификатору")
    @ApiResponse(responseCode = "200", description = "Данные заявки.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public RentResponse get(@PathVariable Long rentId) {
        return rentService.get(rentId, SecurityUtils.currentUserId());
    }

    @PatchMapping("/{rentId}")
    @Operation(summary = "Обновить заявку", description = "Изменяет статус или способ связи в заявке")
    @ApiResponse(responseCode = "200", description = "Обновлённая заявка.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public RentResponse update(@PathVariable Long rentId, @Valid @RequestBody UpdateRentRequest request) {
        return rentService.update(rentId, SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/{rentId}/close")
    @Operation(summary = "Закрыть заявку", description = "Помечает заявку как закрытую")
    @ApiResponse(responseCode = "200", description = "Заявка закрыта.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    public RentResponse close(@PathVariable Long rentId) {
        return rentService.close(rentId, SecurityUtils.currentUserId());
    }
}
