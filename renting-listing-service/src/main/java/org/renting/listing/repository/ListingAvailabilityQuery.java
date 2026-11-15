package org.renting.listing.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/** Read-only query against booking-owned rows; this module never maps or writes bookings. */
@Repository
@RequiredArgsConstructor
public class ListingAvailabilityQuery {
    private final JdbcTemplate jdbcTemplate;

    public List<Long> findUnavailableListingIds(LocalDate startDate, LocalDate endDate) {
        return jdbcTemplate.queryForList("""
                SELECT DISTINCT listing_id
                FROM bookings
                WHERE status IN ('PENDING', 'ACCEPTED')
                  AND start_date < ?
                  AND end_date > ?
                """, Long.class, endDate, startDate);
    }
}
