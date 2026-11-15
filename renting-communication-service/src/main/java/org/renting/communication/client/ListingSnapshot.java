package org.renting.communication.client;

import org.renting.communication.domain.enums.RentMode;

public record ListingSnapshot(Long id, Long ownerId, RentMode rentMode, boolean active) { }
