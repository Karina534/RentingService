package org.renting.communication.service;

import lombok.RequiredArgsConstructor;
import org.renting.communication.client.ListingClient;
import org.renting.communication.client.ListingSnapshot;
import org.renting.communication.domain.entity.RentEntity;
import org.renting.communication.domain.enums.CommunicationMethod;
import org.renting.communication.domain.enums.RentMode;
import org.renting.communication.domain.enums.RentStatus;
import org.renting.communication.dto.rent.CreateRentRequest;
import org.renting.communication.dto.rent.RentResponse;
import org.renting.communication.dto.rent.UpdateRentRequest;
import org.renting.communication.mapper.RentMapper;
import org.renting.communication.repository.RentRepository;
import org.renting.common.dto.common.PageResponse;
import org.renting.common.exception.BusinessException;
import org.renting.common.exception.ConflictException;
import org.renting.common.exception.ForbiddenException;
import org.renting.common.exception.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RentService {
    private final RentRepository rentRepository;
    private final ListingClient listingClient;
    private final ChatService chatService;
    private final RentMapper rentMapper;

    @Transactional
    public RentResponse create(Long guestId, CreateRentRequest request) {
        ListingSnapshot listing = listingClient.getSnapshot(request.getListingId());
        if (listing.rentMode() != RentMode.MONTHLY) throw new BusinessException("Rent inquiries are only for MONTHLY listings");
        if (!listing.active()) throw new BusinessException("Listing is not active");
        if (guestId.equals(listing.ownerId())) throw new BusinessException("Cannot create rent inquiry for own listing");

        Optional<RentEntity> existing = rentRepository.findByListingIdAndGuestIdAndStatusIn(
                request.getListingId(), guestId, List.of(RentStatus.NEW, RentStatus.IN_PROGRESS));
        RentEntity rent = existing.orElseGet(() -> rentRepository.save(RentEntity.builder()
                .listingId(request.getListingId()).guestId(guestId)
                .communicationMethod(request.getCommunicationMethod()).status(RentStatus.NEW).build()));
        if (request.getCommunicationMethod() == CommunicationMethod.CHAT && listing.ownerId() != null) {
            chatService.findOrCreateForListing(listing.id(), guestId, listing.ownerId());
        }
        return rentMapper.toResponse(rent);
    }

    @Transactional(readOnly = true)
    public PageResponse<RentResponse> list(Long guestId, RentStatus status, Pageable pageable) {
        Page<RentEntity> page = status == null ? rentRepository.findByGuestId(guestId, pageable)
                : rentRepository.findByGuestIdAndStatus(guestId, status, pageable);
        return PageResponse.from(page, page.map(rentMapper::toResponse).getContent());
    }

    @Transactional(readOnly = true)
    public RentResponse get(Long rentId, Long userId) {
        RentEntity rent = findRent(rentId);
        assertGuestOrOwner(rent, userId);
        return rentMapper.toResponse(rent);
    }

    @Transactional
    public RentResponse update(Long rentId, Long userId, UpdateRentRequest request) {
        RentEntity rent = findRent(rentId);
        assertOwner(rent, userId);
        if (request.getStatus() != null) { validateStatusTransition(rent.getStatus(), request.getStatus()); rent.setStatus(request.getStatus()); }
        if (request.getCommunicationMethod() != null) rent.setCommunicationMethod(request.getCommunicationMethod());
        return rentMapper.toResponse(rentRepository.save(rent));
    }

    @Transactional
    public RentResponse close(Long rentId, Long userId) {
        RentEntity rent = findRent(rentId);
        assertOwner(rent, userId);
        if (rent.getStatus() == RentStatus.CLOSED) throw new ConflictException("Rent is already closed");
        rent.setStatus(RentStatus.CLOSED);
        return rentMapper.toResponse(rentRepository.save(rent));
    }

    private void validateStatusTransition(RentStatus current, RentStatus next) {
        if (current == RentStatus.CLOSED) throw new ConflictException("Closed rent cannot be updated");
        if (current == RentStatus.NEW && (next == RentStatus.CLOSED || next == RentStatus.IN_PROGRESS)) return;
        if (current == RentStatus.IN_PROGRESS && (next == RentStatus.CLOSED || next == RentStatus.IN_PROGRESS)) return;
        throw new ConflictException("Invalid status transition");
    }

    private RentEntity findRent(Long rentId) {
        return rentRepository.findById(rentId).orElseThrow(() -> new NotFoundException("Rent not found"));
    }

    private void assertGuestOrOwner(RentEntity rent, Long userId) {
        boolean guest = rent.getGuestId().equals(userId);
        boolean owner = listingClient.getSnapshot(rent.getListingId()).ownerId() != null
                && listingClient.getSnapshot(rent.getListingId()).ownerId().equals(userId);
        if (!guest && !owner) throw new ForbiddenException("Access denied");
    }

    private void assertOwner(RentEntity rent, Long userId) {
        if (!userId.equals(listingClient.getSnapshot(rent.getListingId()).ownerId()))
            throw new ForbiddenException("Only listing owner can update rent");
    }
}
