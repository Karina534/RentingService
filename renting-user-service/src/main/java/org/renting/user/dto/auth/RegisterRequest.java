package org.renting.user.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank
    @Email
    @Schema(description = "На этот адрес будет отправлен код подтверждения.", example = "guest@example.test")
    private String email;

    @NotBlank
    @Size(min = 3, max = 50)
    @Schema(example = "Гость")
    private String username;

    @NotBlank
    @Pattern(regexp = "^[+]?[0-9]+$")
    @Schema(example = "+79990000123")
    private String phone;

    @NotBlank
    @Size(min = 6)
    @Schema(example = "DemoPassword123")
    private String password;
}
