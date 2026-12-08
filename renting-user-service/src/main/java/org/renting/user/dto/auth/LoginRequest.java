package org.renting.user.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank
    @Email
    @Schema(description = "Адрес зарегистрированного пользователя.", example = "guest@example.test")
    private String email;

    @NotBlank
    @Size(min = 6)
    @Schema(description = "Пароль тестовой учётной записи.", example = "DemoPassword123")
    private String password;
}
