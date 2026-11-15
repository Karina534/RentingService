package org.renting.user.controller;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.renting.common.exception.ForbiddenException;
import org.renting.user.dto.user.NotificationAddressResponse;
import org.renting.user.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Hidden
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/internal/users")
public class InternalNotificationController {
    private final UserService userService;

    @Value("${app.internal-service-token:}")
    private String internalServiceToken;

    @GetMapping("/{userId}/notification-address")
    public NotificationAddressResponse notificationAddress(
            @PathVariable Long userId,
            @RequestHeader(name = "X-Internal-Service-Token", required = false) String suppliedToken) {
        if (internalServiceToken == null || internalServiceToken.isBlank()
                || suppliedToken == null
                || !MessageDigest.isEqual(internalServiceToken.getBytes(StandardCharsets.UTF_8),
                suppliedToken.getBytes(StandardCharsets.UTF_8))) {
            throw new ForbiddenException("Internal service authentication required");
        }
        return userService.getNotificationAddress(userId);
    }
}
