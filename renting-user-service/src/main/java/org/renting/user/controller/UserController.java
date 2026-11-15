package org.renting.user.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.renting.user.dto.user.UpdateMeRequest;
import org.renting.user.dto.user.UserMeResponse;
import org.renting.user.dto.user.UserProfileResponse;
import org.renting.common.security.SecurityUtils;
import org.renting.user.service.AuthService;
import org.renting.user.service.UserProfileService;
import org.renting.user.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "Users", description = "Профиль и настройки текущего пользователя")
public class UserController {

    private final UserService userService;
    private final AuthService authService;
    private final UserProfileService userProfileService;

    @GetMapping("/users/me")
    @Operation(summary = "Мой профиль", description = "Возвращает данные текущего пользователя")
    public UserMeResponse getMe() {
        return userService.getMe(SecurityUtils.currentUserId());
    }

    @GetMapping("/users/me/profile")
    @Operation(summary = "Полный профиль", description = "Возвращает профиль и историю объявлений, бронирований и заявок")
    public UserProfileResponse getProfile() {
        return userProfileService.getCurrentProfile(SecurityUtils.currentUserId());
    }

    @PatchMapping("/users/me")
    @Operation(summary = "Обновить профиль", description = "Обновляет данные текущего пользователя")
    public UserMeResponse updateMe(@Valid @RequestBody UpdateMeRequest request) {
        return userService.updateMe(SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/users/me/email/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Повторная отправка email", description = "Генерирует новый токен подтверждения и отправляет письмо")
    public void resendVerifyEmail() {
        authService.resendVerification(SecurityUtils.currentUserId());
    }

}
