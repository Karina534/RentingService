package org.renting.communication.dto.chat;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateChatRequest {
    @NotNull
    private Long listingId;

    @NotNull
    private Long otherUserId;
}
