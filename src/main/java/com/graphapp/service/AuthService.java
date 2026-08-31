package com.graphapp.service;

import com.graphapp.dto.AuthRequest;
import com.graphapp.dto.AuthResponse;
import com.graphapp.dto.ChangePasswordRequest;
import com.graphapp.dto.RegisterRequest;
import com.graphapp.dto.UserDTO;
import com.graphapp.model.ActivityAction;
import com.graphapp.model.Role;
import com.graphapp.model.User;
import com.graphapp.model.UserStatus;
import com.graphapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ActivityLogService activityLogService;

    public AuthResponse login(AuthRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalStateException("Account is not active");
        }
        user.setLastActiveAt(java.time.LocalDateTime.now());
        userRepository.save(user);
        activityLogService.log(ActivityAction.USER_LOGIN, user.getId(), "USER", user.getId(), null);
        return AuthResponse.builder()
                .token(jwtService.generateToken(user))
                .user(toDto(user))
                .build();
    }

    public AuthResponse register(RegisterRequest request) {
        if (request.getEmail() == null || request.getEmail().isBlank() || !request.getEmail().contains("@")) {
            throw new IllegalArgumentException("A valid email containing '@' is required");
        }
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already registered");
        }
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new IllegalArgumentException("Username already taken");
        }
        String username = request.getUsername();
        if (username == null || username.isBlank()) {
            username = request.getEmail().split("@")[0].replaceAll("[^a-zA-Z0-9_.]", "").toLowerCase();
        }
        User user = User.builder()
                .email(request.getEmail())
                .username(username)
                .displayName(request.getDisplayName())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .status(UserStatus.ACTIVE)
                .build();
        User saved = userRepository.save(user);
        activityLogService.log(ActivityAction.USER_REGISTER, saved.getId(), "USER", saved.getId(), null);
        return AuthResponse.builder()
                .token(jwtService.generateToken(saved))
                .user(toDto(saved))
                .build();
    }

    public UserDTO getMe(String email) {
        return userRepository.findByEmail(email)
                .map(this::toDto)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    public void changePassword(String email, ChangePasswordRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    public Optional<Long> userIdFromEmail(String email) {
        return userRepository.findByEmail(email).map(User::getId);
    }

    public Optional<Role> roleFromEmail(String email) {
        return userRepository.findByEmail(email).map(User::getRole);
    }

    private UserDTO toDto(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .email(user.getEmail())
                .username(user.getUsername())
                .displayName(user.getDisplayName())
                .role(user.getRole().name())
                .status(user.getStatus().name())
                .createdAt(user.getCreatedAt())
                .lastActiveAt(user.getLastActiveAt())
                .build();
    }
}
