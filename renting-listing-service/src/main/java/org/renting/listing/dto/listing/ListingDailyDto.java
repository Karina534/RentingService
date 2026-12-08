package org.renting.listing.dto.listing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ListingDailyDto {
    @NotNull
    @DecimalMin("0.01")
    @Schema(example = "3200.00")
    private BigDecimal pricePerNight;

    @Min(1)
    @Schema(example = "1")
    private int minNights = 1;

    @Schema(example = "14")
    private Integer maxNights;
    @Schema(example = "15:00")
    private String checkInTime;
    @Schema(example = "12:00")
    private String checkOutTime;
}
