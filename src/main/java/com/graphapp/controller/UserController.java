package com.graphapp.controller;

import com.graphapp.dto.RoleUpgradeRequestDTO;
import com.graphapp.dto.UserDTO;
import com.graphapp.model.RoleUpgradeRequest;
import com.graphapp.repository.RoleUpgradeRequestRepository;
import com.graphapp.service.AuthService;
import com.graphapp.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;
    private final AuthService authService;
    private final RoleUpgradeRequestRepository roleUpgradeRequestRepository;

    @Value("${app.upload.cv-dir:uploads/cv}")
    private String cvUploadDir;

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
        Object rawIds = body.get("ids");
        if (!(rawIds instanceof List<?> list)) {
            return ResponseEntity.badRequest().build();
        }
        List<Long> ids = list.stream()
                .filter(o -> o instanceof Number)
                .map(o -> ((Number) o).longValue())
                .toList();
        if (ids.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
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
    public ResponseEntity<RoleUpgradeRequestDTO> rejectRoleRequest(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        Long adminId = currentUserId();
        return ResponseEntity.ok(userService.rejectRoleRequest(id, adminId, body.get("reviewNote")));
    }

    @GetMapping("/role-requests/{id}/cv")
    public ResponseEntity<Resource> serveCv(@PathVariable Long id) {
        RoleUpgradeRequest request = roleUpgradeRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role request not found"));

        String cvFilePath = request.getCvFilePath();
        if (cvFilePath == null || cvFilePath.isBlank()
                || cvFilePath.contains("/") || cvFilePath.contains("\\") || cvFilePath.contains("..")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid CV path");
        }

        Path baseDir = Paths.get(cvUploadDir).toAbsolutePath().normalize();
        Path file = baseDir.resolve(cvFilePath).normalize();
        if (!file.startsWith(baseDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid CV path");
        }
        if (!Files.exists(file) || !Files.isReadable(file)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CV file not found");
        }

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"cv.pdf\"")
                .body(new FileSystemResource(file));
    }

    private Long currentUserId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return authService.userIdFromEmail(email).orElse(null);
    }
}
