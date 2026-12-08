package org.renting.communication.dto.chat;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;

@Value
@Builder
public class MessageResponse {
    @Schema(example = "31")
    Long id;
    @Schema(example = "17")
    Long chatId;
    @Schema(example = "8")
    Long senderId;
    @Schema(example = "Здравствуйте! Во сколько можно заехать?")
    String content;
    @Schema(example = "2026-12-05T12:15:00Z")
    Instant createdAt;
}
