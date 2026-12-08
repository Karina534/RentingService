package org.renting.user.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.renting.common.config.PublicApiDocumentation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.renting.user.dto.auth.*;
import org.renting.user.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "Auth", description = "Авторизация и верификация пользователя")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Регистрация", description = "Создаёт пользователя и отправляет email для подтверждения")
    @SecurityRequirements
    @ApiResponse(responseCode = "201", description = "Пользователь зарегистрирован. Письмо поставлено в очередь.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/auth/login")
    @Operation(summary = "Вход", description = "Проверяет логин и пароль и выдаёт access и refresh токены")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "Выдана пара access и refresh токенов.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", ref = PublicApiDocumentation.INVALID_CREDENTIALS)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public TokensResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/auth/refresh")
    @Operation(summary = "Обновление токенов", description = "Проверяет refresh token и выдаёт новую пару access и refresh")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "Выдана новая пара токенов. Прежний refresh token отозван.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", ref = PublicApiDocumentation.INVALID_CREDENTIALS)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public TokensResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Выход", description = "Отзывает refresh token текущей сессии")
    @ApiResponse(responseCode = "204", description = "Сессия закрыта.",
            content = @Content)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public void logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
    }

    @PostMapping("/users/email/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Подтверждение email", description = "Подтверждает email по токену из письма")
    @SecurityRequirements
    @ApiResponse(responseCode = "204", description = "Адрес электронной почты подтверждён.",
            content = @Content)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public void confirmEmail(@Valid @RequestBody EmailConfirmRequest request) {
        authService.confirmEmail(request);
    }
}
