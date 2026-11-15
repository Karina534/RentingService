package org.renting.booking.client;

import org.renting.booking.domain.enums.RentMode;
import java.math.BigDecimal;

public record ListingSnapshot(
    Long id,
    Long ownerId,
    RentMode rentMode,
    boolean active,
    BigDecimal pricePerNight,
    Integer minNights,
    Integer maxNights
) { }
