package org.renting.communication.dto.chat;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SendMessageRequest {
    @NotBlank
    @Schema(description = "Текст сообщения, которое увидит другой участник чата.", example = "Здравствуйте! Во сколько можно заехать?")
    private String content;
}
