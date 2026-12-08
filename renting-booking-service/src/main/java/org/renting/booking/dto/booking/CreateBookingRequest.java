package org.renting.booking.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateBookingRequest {
    @NotNull
    @Schema(description = "Идентификатор активного посуточного объявления.", example = "42")
    private Long listingId;

    @NotNull
    @Schema(description = "Дата заезда.", example = "2027-01-15")
    private LocalDate startDate;

    @NotNull
    @Schema(description = "Дата выезда. Должна быть позже startDate.", example = "2027-01-18")
    private LocalDate endDate;
}
