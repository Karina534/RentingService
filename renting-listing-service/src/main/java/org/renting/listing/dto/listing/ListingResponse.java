package org.renting.listing.dto.listing;

import lombok.Builder;
import lombok.Value;
import org.renting.listing.domain.enums.HouseType;
import org.renting.listing.domain.enums.RentMode;

import java.time.Instant;

@Value
@Builder
public class ListingResponse {
    Long id;
    Long ownerId;
    RentMode rentMode;
    String title;
    String description;
    String address;
    Double lat;
    Double lng;
    HouseType houseType;
    boolean isActive;
    Instant createdAt;
}
