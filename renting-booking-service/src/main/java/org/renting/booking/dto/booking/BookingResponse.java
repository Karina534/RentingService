package org.renting.booking.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;
import org.renting.booking.domain.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Value
@Builder
public class BookingResponse {
    @Schema(example = "125")
    Long id;
    @Schema(example = "42")
    Long listingId;
    @Schema(example = "8")
    Long guestId;
    @Schema(example = "PENDING")
    BookingStatus status;
    @Schema(example = "2027-01-15")
    LocalDate startDate;
    @Schema(example = "2027-01-18")
    LocalDate endDate;
    @Schema(example = "3200.00")
    BigDecimal pricePerNightSnapshot;
    @Schema(example = "9600.00")
    BigDecimal totalAmount;
    Instant createdAt;
}
