package org.renting.communication.controller;

import lombok.RequiredArgsConstructor;
import org.renting.communication.dto.rent.RentResponse;
import org.renting.communication.mapper.RentMapper;
import org.renting.communication.repository.RentRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/internal/users/{userId}/rents")
public class CommunicationInternalController {
    private final RentRepository rentRepository;
    private final RentMapper rentMapper;

    @GetMapping("/guest")
    @Transactional(readOnly = true)
    public List<RentResponse> guestHistory(@PathVariable Long userId) {
        return rentRepository.findByGuestId(userId).stream().map(rentMapper::toResponse).toList();
    }

    @GetMapping("/owner")
    @Transactional(readOnly = true)
    public List<RentResponse> ownerHistory(@PathVariable Long userId) {
        return rentRepository.findByListingOwnerId(userId).stream().map(rentMapper::toResponse).toList();
    }
}
