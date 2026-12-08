package org.renting.user.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class TokensResponse {
    @Schema(description = "Токен для заголовка Authorization. В примере указан заполнитель.", example = "example-access-token")
    String accessToken;
    @Schema(description = "Токен для обновления сессии.", example = "example-refresh-token")
    String refreshToken;
    @Schema(example = "Bearer")
    String tokenType;
    @Schema(example = "PT15M")
    String accessExpiresIn;
    @Schema(example = "P7D")
    String refreshExpiresIn;
}
