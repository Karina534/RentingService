package org.renting.communication.dto.rent;

import lombok.Data;
import org.renting.communication.domain.enums.CommunicationMethod;
import org.renting.communication.domain.enums.RentStatus;

@Data
public class UpdateRentRequest {
    private RentStatus status;
    private CommunicationMethod communicationMethod;
}
