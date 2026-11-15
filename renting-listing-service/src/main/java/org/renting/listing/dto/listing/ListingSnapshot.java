package org.renting.listing.dto.listing;

import org.renting.listing.domain.enums.RentMode;

import java.math.BigDecimal;

public record ListingSnapshot(Long id, Long ownerId, RentMode rentMode, boolean active,
                              BigDecimal pricePerNight, Integer minNights, Integer maxNights) { }
