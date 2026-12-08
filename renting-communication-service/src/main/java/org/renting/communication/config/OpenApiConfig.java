package org.renting.communication.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.renting.common.config.PublicApiDocumentation;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI openAPI() {
        return PublicApiDocumentation.create(
                "Аренда и чаты",
                "Заявки на длительную аренду и обмен сообщениями в чатах объявлений.",
                "content");
    }
}
