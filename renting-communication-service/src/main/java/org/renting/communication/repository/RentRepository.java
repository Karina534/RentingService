package org.renting.communication.repository;

import org.renting.communication.domain.entity.RentEntity;
import org.renting.communication.domain.enums.RentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RentRepository extends JpaRepository<RentEntity, Long> {

    Page<RentEntity> findByGuestIdAndStatus(Long guestId, RentStatus status, Pageable pageable);

    Page<RentEntity> findByGuestId(Long guestId, Pageable pageable);

    List<RentEntity> findByGuestId(Long guestId);

    @org.springframework.data.jpa.repository.Query(value = "SELECT r.* FROM rents r JOIN listings l ON l.id = r.listing_id WHERE l.owner_id = :ownerId", nativeQuery = true)
    List<RentEntity> findByListingOwnerId(@org.springframework.data.repository.query.Param("ownerId") Long ownerId);

    Optional<RentEntity> findFirstByListingIdAndGuestIdOrderByCreatedAtDesc(Long listingId, Long guestId);

    Optional<RentEntity> findByListingIdAndGuestIdAndStatusIn(Long listingId, Long guestId, List<RentStatus> statusList);
}
