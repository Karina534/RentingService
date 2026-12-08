package org.renting.listing.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.renting.common.config.PublicApiDocumentation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.renting.listing.domain.enums.HouseType;
import org.renting.listing.domain.enums.RentMode;
import org.renting.common.dto.common.PageResponse;
import org.renting.listing.dto.listing.*;
import org.renting.common.security.SecurityUtils;
import org.renting.listing.service.ListingService;
import org.springframework.data.domain.Pageable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/listings")
@Tag(name = "Listings", description = "Объявления и фотографии")
public class ListingController {

    private final ListingService listingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать объявление", description = "Создаёт новое объявление с данными аренды и координатами")
    @ApiResponse(responseCode = "201", description = "Объявление создано.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = PublicApiDocumentation.BUSINESS_ERROR)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public ListingResponse create(@Valid @RequestBody CreateListingRequest request) {
        return listingService.create(SecurityUtils.currentUserId(), request);
    }

    @GetMapping
    @Operation(summary = "Поиск объявлений", description = "Возвращает список объявлений по фильтрам, цене, датам и радиусу")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "Страница объявлений по заданным фильтрам.",
            useReturnTypeSchema = true)
    public PageResponse<ListingResponse> search(
            @Parameter(description = "Тип аренды. Укажите его вместе с фильтром цены.")
            @RequestParam(required = false) RentMode rentMode,
            @Parameter(description = "Тип жилья.")
            @RequestParam(required = false) HouseType houseType,
            @Parameter(description = "Нижняя граница цены за ночь или месяц.")
            @RequestParam(required = false) BigDecimal priceMin,
            @Parameter(description = "Верхняя граница цены за ночь или месяц.")
            @RequestParam(required = false) BigDecimal priceMax,
            @Parameter(description = "Широта центра поиска. Используется вместе с lng и radiusKm.")
            @RequestParam(required = false) Double lat,
            @Parameter(description = "Долгота центра поиска. Используется вместе с lat и radiusKm.")
            @RequestParam(required = false) Double lng,
            @Parameter(description = "Радиус поиска в километрах.")
            @RequestParam(required = false) Double radiusKm,
            @Parameter(description = "Начало периода доступности для посуточной аренды.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Конец периода доступности для посуточной аренды.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return listingService.search(rentMode, houseType, priceMin, priceMax, lat, lng, radiusKm, startDate, endDate, pageable);
    }

    @GetMapping("/{listingId}")
    @Operation(summary = "Детали объявления", description = "Возвращает полную информацию об объявлении и его фото")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "Объявление с деталями и фотографиями.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public ListingDetailsResponse get(@PathVariable Long listingId) {
        return listingService.getDetails(listingId);
    }

    @PatchMapping("/{listingId}")
    @Operation(summary = "Обновить объявление", description = "Изменяет основные поля объявления владельцем")
    @ApiResponse(responseCode = "200", description = "Обновлённое объявление.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public ListingResponse update(@PathVariable Long listingId, @Valid @RequestBody UpdateListingRequest request) {
        return listingService.update(listingId, SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/{listingId}/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Активировать объявление", description = "Включает показ объявления в поиске")
    @ApiResponse(responseCode = "204", description = "Объявление активировано.",
            content = @Content)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public void activate(@PathVariable Long listingId) {
        listingService.activate(listingId, SecurityUtils.currentUserId());
    }

    @PostMapping("/{listingId}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Деактивировать объявление", description = "Скрывает объявление из поиска")
    @ApiResponse(responseCode = "204", description = "Объявление снято с показа.",
            content = @Content)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public void deactivate(@PathVariable Long listingId) {
        listingService.deactivate(listingId, SecurityUtils.currentUserId());
    }

    @PostMapping("/{listingId}/photos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить фото", description = "Добавляет фотографию к объявлению")
    @ApiResponse(responseCode = "201", description = "Фотография добавлена.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public PhotoResponse addPhoto(@PathVariable Long listingId, @Valid @RequestBody AddPhotoRequest request) {
        return listingService.addPhoto(listingId, SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/{listingId}/photos")
    @Operation(summary = "Список фото", description = "Возвращает все фотографии объявления")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "Фотографии объявления.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public List<PhotoResponse> listPhotos(@PathVariable Long listingId) {
        return listingService.listPhotos(listingId);
    }

    @PatchMapping("/{listingId}/photos/{photoId}")
    @Operation(summary = "Обновить фото", description = "Меняет признак основного фото или другие параметры фото")
    @ApiResponse(responseCode = "200", description = "Обновлённая фотография.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public PhotoResponse updatePhoto(
            @PathVariable Long listingId,
            @PathVariable Long photoId,
            @Valid @RequestBody UpdatePhotoRequest request) {
        return listingService.updatePhoto(listingId, photoId, SecurityUtils.currentUserId(), request);
    }

    @DeleteMapping("/{listingId}/photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить фото", description = "Удаляет фотографию из объявления")
    @ApiResponse(responseCode = "204", description = "Фотография удалена.",
            content = @Content)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public void deletePhoto(@PathVariable Long listingId, @PathVariable Long photoId) {
        listingService.deletePhoto(listingId, photoId, SecurityUtils.currentUserId());
    }
}
