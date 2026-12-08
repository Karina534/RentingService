package org.renting.user.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.renting.common.config.PublicApiDocumentation;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI openAPI() {
        return PublicApiDocumentation.create(
                "Пользователи и авторизация",
                "Регистрация, подтверждение email, JWT-сессии и профиль пользователя.",
                "email");
    }
}
