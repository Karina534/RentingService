package org.renting.listing.dto.listing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.renting.listing.domain.enums.HouseType;
import org.renting.listing.domain.enums.RentMode;

@Data
public class CreateListingRequest {
    @NotNull
    @Schema(description = "Тип аренды определяет, какой блок цены нужно заполнить.", example = "DAILY")
    private RentMode rentMode;

    @NotBlank
    @Size(min = 3, max = 100)
    @Schema(example = "Студия рядом с метро")
    private String title;

    @Schema(example = "Есть кухня и рабочее место.")
    private String description;

    @NotBlank
    @Size(min = 5)
    @Schema(example = "Санкт-Петербург, Примерная улица, 10")
    private String address;

    @Schema(example = "59.9343")
    private Double latitude;
    @Schema(example = "30.3351")
    private Double longitude;

    @NotNull
    @Schema(example = "STUDIO")
    private HouseType houseType;

    @Valid
    @Schema(description = "Условия посуточной аренды для типа DAILY.")
    private ListingDailyDto daily;

    @Valid
    @Schema(description = "Условия долгосрочной аренды для типа MONTHLY.")
    private ListingMonthlyDto monthly;
}
