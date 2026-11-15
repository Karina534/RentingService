package org.renting.communication.dto.rent;

import lombok.Builder;
import lombok.Value;
import org.renting.communication.domain.enums.CommunicationMethod;
import org.renting.communication.domain.enums.RentStatus;

import java.time.Instant;

@Value
@Builder
public class RentResponse {
    Long id;
    Long listingId;
    Long guestId;
    CommunicationMethod communicationMethod;
    RentStatus status;
    Instant createdAt;
}
