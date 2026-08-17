package com.graphapp.service;

import com.graphapp.dto.RoleUpgradeRequestDTO;
import com.graphapp.dto.UpdateProfileRequest;
import com.graphapp.dto.UserDTO;
import com.graphapp.model.ActivityAction;
import com.graphapp.model.Role;
import com.graphapp.model.RoleUpgradeRequest;
import com.graphapp.model.UpgradeStatus;
import com.graphapp.model.User;
import com.graphapp.model.UserStatus;
import com.graphapp.repository.RoleUpgradeRequestRepository;
import com.graphapp.repository.UserRepository;
import com.graphapp.service.ActivityLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleUpgradeRequestRepository roleUpgradeRequestRepository;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    @Override
    public Page<UserDTO> listUsers(String search, String role, String status, Pageable pageable) {
        Specification<User> spec = buildSpecification(search, role, status);
        return userRepository.findAll(spec, pageable).map(this::toDto);
    }

    @Override
    public UserDTO updateRole(Long userId, String newRole) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));
        user.setRole(Role.valueOf(newRole.toUpperCase()));
        return toDto(userRepository.save(user));
    }

    @Override
    public UserDTO updateStatus(Long userId, String newStatus) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));
        user.setStatus(UserStatus.valueOf(newStatus.toUpperCase()));
        return toDto(userRepository.save(user));
    }

    @Override
    public UserDTO getUser(Long userId) {
        return userRepository.findById(userId)
                .map(this::toDto)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));
    }

    @Override
    public UserDTO changeAccessControl(Long userId, String newRole) {
        Role role = Role.valueOf(newRole.toUpperCase());
        if (role != Role.USER && role != Role.CONTRIBUTOR) {
            throw new IllegalArgumentException("Access control can only switch between USER and CONTRIBUTOR");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));
        user.setRole(role);
        User saved = userRepository.save(user);
        activityLogService.log(ActivityAction.USER_ROLE_CHANGED, userId, "USER", userId,
                "Role changed to " + role.name());
        return toDto(saved);
    }

    @Override
    public List<RoleUpgradeRequestDTO> listRoleRequests() {
        return roleUpgradeRequestRepository.findByStatus(UpgradeStatus.PENDING).stream()
                .map(this::toUpgradeDto)
                .collect(Collectors.toList());
    }

    @Override
    public RoleUpgradeRequestDTO getMyRoleRequest(Long userId) {
        return roleUpgradeRequestRepository.findTopByUserIdOrderByCreatedAtDesc(userId)
                .map(this::toUpgradeDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No role request found for user: " + userId));
    }

    @Override
    public RoleUpgradeRequestDTO approveRoleRequest(Long requestId, Long adminId) {
        RoleUpgradeRequest request = roleUpgradeRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));
        request.setStatus(UpgradeStatus.APPROVED);
        request.setReviewedBy(adminId);
        request.setReviewedAt(LocalDateTime.now());
        RoleUpgradeRequest saved = roleUpgradeRequestRepository.save(request);

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found: " + request.getUserId()));
        user.setRole(request.getRequestedRole());
        userRepository.save(user);
        activityLogService.log(ActivityAction.ROLE_UPGRADE_APPROVED, request.getUserId(), "USER",
                request.getUserId(), "Approved upgrade to " + request.getRequestedRole());
        notificationService.createNotification(request.getUserId(), "ROLE_UPGRADE_APPROVED",
                "Role upgrade approved",
                "Your request to become " + request.getRequestedRole().name() + " has been approved.",
                request.getId());
        return toUpgradeDto(saved);
    }

    @Override
    public RoleUpgradeRequestDTO rejectRoleRequest(Long requestId, Long adminId, String reviewNote) {
        RoleUpgradeRequest request = roleUpgradeRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));
        request.setStatus(UpgradeStatus.REJECTED);
        request.setReviewedBy(adminId);
        request.setReviewNote(reviewNote);
        request.setReviewedAt(LocalDateTime.now());
        RoleUpgradeRequest saved = roleUpgradeRequestRepository.save(request);
        activityLogService.log(ActivityAction.ROLE_UPGRADE_REJECTED, request.getUserId(), "USER",
                request.getUserId(), "Rejected upgrade to " + request.getRequestedRole());
        notificationService.createNotification(request.getUserId(), "ROLE_UPGRADE_REJECTED",
                "Role upgrade rejected",
                "Your request to become " + request.getRequestedRole().name() + " was rejected."
                        + (reviewNote != null && !reviewNote.isBlank() ? " Reason: " + reviewNote : ""),
                request.getId());
        return toUpgradeDto(saved);
    }

    @Override
    public void deleteUser(Long userId) {
        userRepository.deleteById(userId);
    }

    @Override
    public void deleteUsers(List<Long> ids) {
        userRepository.deleteAllById(ids);
    }

    @Override
    public long countTotal() {
        return userRepository.count();
    }

    @Override
    public UserDTO updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));
        if (request.getDisplayName() != null && !request.getDisplayName().isBlank()) {
            user.setDisplayName(request.getDisplayName());
        }
        return toDto(userRepository.save(user));
    }

    private Specification<User> buildSpecification(String search, String role, String status) {
        List<Specification<User>> specs = new ArrayList<>();

        if (search != null && !search.isBlank()) {
            String like = "%" + search.trim().toLowerCase() + "%";
            specs.add((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("email")), like),
                    cb.like(cb.lower(root.get("displayName")), like)
            ));
        }
        if (role != null && !role.isBlank()) {
            specs.add((root, query, cb) -> cb.equal(root.get("role"), Role.valueOf(role.toUpperCase())));
        }
        if (status != null && !status.isBlank()) {
            specs.add((root, query, cb) -> cb.equal(root.get("status"), UserStatus.valueOf(status.toUpperCase())));
        }

        Specification<User> result = Specification.where(null);
        for (Specification<User> s : specs) {
            result = result.and(s);
        }
        return result;
    }

    UserDTO toDto(User user) {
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

    RoleUpgradeRequestDTO toUpgradeDto(RoleUpgradeRequest request) {
        String username = userRepository.findById(request.getUserId())
                .map(User::getUsername)
                .orElse(null);
        return RoleUpgradeRequestDTO.builder()
                .id(request.getId())
                .userId(request.getUserId())
                .username(username)
                .requestedRole(request.getRequestedRole().name())
                .status(request.getStatus().name())
                .reason(request.getReason())
                .cvFilePath(request.getCvFilePath())
                .reviewNote(request.getReviewNote())
                .reviewedBy(request.getReviewedBy())
                .createdAt(request.getCreatedAt())
                .reviewedAt(request.getReviewedAt())
                .build();
    }
}
