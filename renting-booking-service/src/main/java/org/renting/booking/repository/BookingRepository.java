package org.renting.booking.repository;

import jakarta.persistence.LockModeType;
import org.renting.booking.domain.entity.BookingEntity;
import org.renting.booking.domain.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<BookingEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BookingEntity b WHERE b.id = :bookingId")
    Optional<BookingEntity> findByIdForUpdate(@Param("bookingId") Long bookingId);

    Page<BookingEntity> findByGuestIdAndStatus(Long guestId, BookingStatus status, Pageable pageable);

    Page<BookingEntity> findByGuestId(Long guestId, Pageable pageable);

    List<BookingEntity> findByGuestId(Long guestId);

    @Query(value = "SELECT b.* FROM bookings b JOIN listings l ON l.id = b.listing_id WHERE l.owner_id = :ownerId",
        nativeQuery = true)
    List<BookingEntity> findByListingOwnerId(@Param("ownerId") Long ownerId);

    @Query("""
            SELECT COUNT(b) > 0 FROM BookingEntity b
            WHERE b.listingId = :listingId
              AND b.status IN :activeStatuses
              AND b.startDate < :endDate
              AND b.endDate > :startDate
            """)
    boolean existsOverlappingBooking(
            @Param("listingId") Long listingId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses);

    boolean existsByListingIdAndStatusIn(Long listingId, Collection<BookingStatus> statuses);
}
