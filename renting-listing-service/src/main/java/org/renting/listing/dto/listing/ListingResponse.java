package org.renting.listing.dto.listing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;
import org.renting.listing.domain.enums.HouseType;
import org.renting.listing.domain.enums.RentMode;

import java.time.Instant;

@Value
@Builder
public class ListingResponse {
    @Schema(example = "42")
    Long id;
    @Schema(example = "7")
    Long ownerId;
    @Schema(example = "DAILY")
    RentMode rentMode;
    @Schema(example = "Студия рядом с метро")
    String title;
    String description;
    String address;
    Double lat;
    Double lng;
    @Schema(example = "STUDIO")
    HouseType houseType;
    boolean isActive;
    Instant createdAt;
}
