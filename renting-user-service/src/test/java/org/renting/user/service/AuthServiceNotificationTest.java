package org.renting.user.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.renting.common.config.AppProperties;
import org.renting.common.notification.EmailNotificationEvent;
import org.renting.common.notification.EmailNotificationType;
import org.renting.common.notification.NotificationOutboxService;
import org.renting.user.domain.entity.UserEntity;
import org.renting.user.dto.auth.RegisterRequest;
import org.renting.user.repository.EmailVerificationTokenRepository;
import org.renting.user.repository.RefreshTokenRepository;
import org.renting.user.repository.UserRepository;
import org.renting.common.security.JwtTokenProvider;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceNotificationTest {
    @Mock UserRepository userRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock EmailVerificationTokenRepository emailVerificationTokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock AuthenticationManager authenticationManager;
    @Mock NotificationOutboxService notificationOutboxService;
    @Mock AppProperties appProperties;
    @InjectMocks AuthService authService;

    @Test
    void registrationWritesVerificationEventToOutbox() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("new-user@example.com");
        request.setUsername("new-user");
        request.setPhone("+79200000000");
        request.setPassword("password");
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("password-hash");
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> {
            UserEntity user = invocation.getArgument(0);
            user.setId(55L);
            user.setCreatedAt(Instant.now());
            return user;
        });
        when(appProperties.getJwt()).thenReturn(new AppProperties.Jwt());

        authService.register(request);

        ArgumentCaptor<EmailNotificationEvent> event = ArgumentCaptor.forClass(EmailNotificationEvent.class);
        verify(notificationOutboxService).enqueue(eq("user-service"), event.capture());
        assertNotNull(event.getValue().eventId());
        assertEquals(EmailNotificationType.EMAIL_VERIFICATION, event.getValue().type());
        assertEquals(55L, event.getValue().recipientUserId());
        assertNotNull(event.getValue().verificationToken());
    }
}
