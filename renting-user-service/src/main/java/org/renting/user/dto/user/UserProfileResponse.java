package org.renting.user.dto.user;

import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.List;

@Value
@Builder
public class UserProfileResponse {
    Long id;
    String username;
    String phone;
    boolean verified;
    Instant createdAt;
    List<?> ownedListings;
    List<?> guestBookingHistory;
    List<?> guestRentHistory;
    List<?> ownerBookingHistory;
    List<?> ownerRentHistory;
}
