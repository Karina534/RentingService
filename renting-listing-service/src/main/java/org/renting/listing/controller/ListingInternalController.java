package org.renting.listing.controller;

import lombok.RequiredArgsConstructor;
import org.renting.listing.domain.entity.ListingEntity;
import org.renting.listing.domain.enums.RentMode;
import org.renting.listing.dto.listing.ListingResponse;
import org.renting.listing.dto.listing.ListingSnapshot;
import org.renting.listing.mapper.ListingMapper;
import org.renting.listing.repository.ListingRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/internal")
public class ListingInternalController {
    private final ListingRepository listingRepository;
    private final ListingMapper listingMapper;

    @GetMapping("/listings/{listingId}/snapshot")
    @Transactional(readOnly = true)
    public ListingSnapshot snapshot(@PathVariable Long listingId) {
        ListingEntity listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new org.renting.common.exception.NotFoundException("Listing not found"));
        return new ListingSnapshot(listing.getId(), listing.getOwnerId(), listing.getRentMode(), listing.isActive(),
                listing.getDaily() == null ? null : listing.getDaily().getPricePerNight(),
                listing.getDaily() == null ? null : listing.getDaily().getMinNights(),
                listing.getDaily() == null ? null : listing.getDaily().getMaxNights());
    }

    @GetMapping("/users/{userId}/listings")
    @Transactional(readOnly = true)
    public List<ListingResponse> ownedBy(@PathVariable Long userId) {
        return listingRepository.findByOwnerId(userId).stream().map(listingMapper::toResponse).toList();
    }

    @GetMapping("/users/{userId}/listings/daily")
    @Transactional(readOnly = true)
    public List<ListingResponse> dailyOwnedBy(@PathVariable Long userId) {
        return listingRepository.findByOwnerIdAndRentMode(userId, RentMode.DAILY).stream()
                .map(listingMapper::toResponse).toList();
    }
}
