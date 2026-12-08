package org.renting.booking.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.renting.common.config.PublicApiDocumentation;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI openAPI() {
        return PublicApiDocumentation.create(
                "Бронирования и оплата",
                "Посуточные бронирования, их статусы и оплата через учебный шлюз.",
                "listingId");
    }
}
