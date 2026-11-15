package org.renting.listing.repository;

import org.renting.listing.domain.entity.ListingEntity;
import org.renting.listing.domain.enums.RentMode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface ListingRepository extends JpaRepository<ListingEntity, Long>, JpaSpecificationExecutor<ListingEntity> {

    List<ListingEntity> findByOwnerId(Long ownerId);
    List<ListingEntity> findByOwnerIdAndRentMode(Long ownerId, RentMode rentMode);
}
