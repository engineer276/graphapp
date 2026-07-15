package com.graphapp.controller;

import com.graphapp.dto.RoleUpgradeRequestDTO;
import com.graphapp.dto.UserDTO;
import com.graphapp.service.AuthService;
import com.graphapp.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    @GetMapping("/users")
    public ResponseEntity<Page<UserDTO>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            Pageable pageable) {
        return ResponseEntity.ok(userService.listUsers(search, role, status, pageable));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<UserDTO> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUser(id));
    }

    @PatchMapping("/users/{id}/role")
    public ResponseEntity<UserDTO> updateRole(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(userService.updateRole(id, body.get("role")));
    }

    @PatchMapping("/users/{id}/access-control")
    public ResponseEntity<UserDTO> changeAccessControl(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(userService.changeAccessControl(id, body.get("role")));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserDTO> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(userService.updateStatus(id, body.get("status")));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/users/bulk")
    public ResponseEntity<Void> deleteBulk(@RequestBody Map<String, Object> body) {
        List<Long> ids = (List<Long>) body.get("ids");
        userService.deleteUsers(ids);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/role-requests")
    public ResponseEntity<List<RoleUpgradeRequestDTO>> listRoleRequests() {
        return ResponseEntity.ok(userService.listRoleRequests());
    }

    @PostMapping("/role-requests/{id}/approve")
    public ResponseEntity<RoleUpgradeRequestDTO> approveRoleRequest(@PathVariable Long id) {
        Long adminId = currentUserId();
        return ResponseEntity.ok(userService.approveRoleRequest(id, adminId));
    }

    @PostMapping("/role-requests/{id}/reject")
    public ResponseEntity<RoleUpgradeRequestDTO> rejectRoleRequest(@PathVariable Long id) {
        Long adminId = currentUserId();
        return ResponseEntity.ok(userService.rejectRoleRequest(id, adminId));
    }

    private Long currentUserId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return authService.userIdFromEmail(email).orElse(null);
    }
}
