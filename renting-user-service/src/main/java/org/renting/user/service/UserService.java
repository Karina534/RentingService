package org.renting.user.service;

import lombok.RequiredArgsConstructor;
import org.renting.common.exception.ConflictException;
import org.renting.common.exception.NotFoundException;
import org.renting.user.domain.entity.UserEntity;
import org.renting.user.dto.user.UpdateMeRequest;
import org.renting.user.dto.user.UserMeResponse;
import org.renting.user.dto.user.NotificationAddressResponse;
import org.renting.user.mapper.UserMapper;
import org.renting.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    @Transactional(readOnly = true)
    public UserMeResponse getMe(Long userId) { return userMapper.toMeResponse(findUser(userId)); }

    @Transactional(readOnly = true)
    public NotificationAddressResponse getNotificationAddress(Long userId) {
        UserEntity user = findUser(userId);
        return new NotificationAddressResponse(user.getId(), user.getEmail());
    }

    @Transactional
    public UserMeResponse updateMe(Long userId, UpdateMeRequest request) {
        UserEntity user = findUser(userId);
        if (request.getUsername() != null) user.setUsername(request.getUsername());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getPassword() != null) user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) throw new ConflictException("Email already in use");
            user.setEmail(request.getEmail());
            user.setVerified(false);
            authService.resendVerification(userId);
        }
        return userMapper.toMeResponse(userRepository.save(user));
    }

    private UserEntity findUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
    }
}
