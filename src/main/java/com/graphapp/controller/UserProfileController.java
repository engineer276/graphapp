package com.graphapp.controller;

import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.model.ActivityAction;
import com.graphapp.model.Role;
import com.graphapp.model.RoleUpgradeRequest;
import com.graphapp.model.UpgradeStatus;
import com.graphapp.repository.RoleUpgradeRequestRepository;
import com.graphapp.service.ActivityLogService;
import com.graphapp.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@PreAuthorize("hasRole('USER')")
public class UserProfileController {

    private final AuthService authService;
    private final RoleUpgradeRequestRepository roleUpgradeRequestRepository;
    private final ActivityLogService activityLogService;

    @PostMapping("/request-upgrade")
    public ResponseEntity<Map<String, String>> requestUpgrade(@Valid @RequestBody Map<String, String> body) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Long userId = authService.userIdFromEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        RoleUpgradeRequest request = RoleUpgradeRequest.builder()
                .userId(userId)
                .requestedRole(Role.CONTRIBUTOR)
                .status(UpgradeStatus.PENDING)
                .reason(body.get("reason"))
                .cvFilePath(body.get("cvFilePath"))
                .build();
        roleUpgradeRequestRepository.save(request);
        activityLogService.log(ActivityAction.ROLE_UPGRADE_REQUESTED, userId, "USER", userId,
                "Requested upgrade to CONTRIBUTOR");

        return ResponseEntity.ok(Map.of("status", "PENDING"));
    }
}
