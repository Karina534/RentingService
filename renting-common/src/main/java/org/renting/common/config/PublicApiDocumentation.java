package org.renting.common.config;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.renting.common.dto.error.ErrorResponse;
import org.renting.common.dto.error.ValidationErrorResponse;

import java.util.List;
import java.util.Map;

public final class PublicApiDocumentation {
    public static final String BUSINESS_ERROR = "#/components/responses/BusinessError";
    public static final String INVALID_CREDENTIALS = "#/components/responses/InvalidCredentials";
    public static final String FORBIDDEN = "#/components/responses/Forbidden";
    public static final String NOT_FOUND = "#/components/responses/NotFound";
    public static final String CONFLICT = "#/components/responses/Conflict";
    public static final String VALIDATION_ERROR = "#/components/responses/ValidationError";
    public static final String PROFILE_DEPENDENCY_ERROR = "#/components/responses/ProfileDependencyError";

    private PublicApiDocumentation() {
    }

    public static OpenAPI create(String title, String description, String validationExampleField) {
        Components components = new Components();
        ModelConverters converters = ModelConverters.getInstance(true);
        converters.readAll(ErrorResponse.class).forEach(components::addSchemas);
        converters.readAll(ValidationErrorResponse.class).forEach(components::addSchemas);
        Schema<?> errorSchema = components.getSchemas().get("ErrorResponse");
        errorSchema.getProperties().get("details").setAdditionalProperties(true);
        components
                .addSecuritySchemes("BearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Access token из ответа на вход или обновление сессии."))
                .addResponses("BusinessError", response(
                        "Запрос нарушает правило операции.", "ErrorResponse", null))
                .addResponses("InvalidCredentials", response(
                        "Учётные данные или токен сессии недействительны.", "ErrorResponse", null))
                .addResponses("Forbidden", response(
                        "Нужен действующий access token или у пользователя нет прав на действие. "
                                + "Если запрос остановлен до контроллера, тело ошибки может отсутствовать.",
                        "ErrorResponse", null))
                .addResponses("NotFound", response(
                        "Запрошенный объект или связанная запись не найдены.", "ErrorResponse", null))
                .addResponses("Conflict", response(
                        "Операция конфликтует с текущим состоянием объекта или существующей записью.",
                        "ErrorResponse", null))
                .addResponses("ValidationError", response(
                        "Одно или несколько полей тела запроса не прошли проверку.", "ValidationErrorResponse",
                        Map.of("code", "VALIDATION_ERROR", "message", "Validation failed",
                                "fieldErrors", List.of(Map.of("field", validationExampleField,
                                        "message", "must not be null")))))
                .addResponses("ProfileDependencyError", response(
                        "Не удалось получить данные профиля из зависимого сервиса.", "ErrorResponse", null));
        return new OpenAPI()
                .info(new Info().title(title).description(description).version("1.0.0"))
                .servers(List.of(new Server().url("/").description("Сервер, на котором открыт Swagger UI")))
                .addSecurityItem(new SecurityRequirement().addList("BearerAuth"))
                .components(components);
    }

    private static ApiResponse response(String description, String schemaName, Object example) {
        MediaType json = new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + schemaName));
        if (example != null) {
            json.addExamples("Незаполненное поле", new Example().value(example));
        }
        return new ApiResponse().description(description)
                .content(new Content().addMediaType("application/json", json));
    }
}
