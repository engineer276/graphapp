package com.graphapp.controller;

import com.graphapp.dto.NotificationDTO;
import com.graphapp.model.Role;
import com.graphapp.service.AuthService;
import com.graphapp.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final AuthService authService;

    @GetMapping
    public ResponseEntity<List<NotificationDTO>> getNotifications() {
        Long userId = currentUserId();
        Role role = currentRole();
        return ResponseEntity.ok(notificationService.getUserNotifications(userId, role));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount() {
        Long userId = currentUserId();
        Role role = currentRole();
        return ResponseEntity.ok(Map.of("count", notificationService.getUnreadCount(userId, role)));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long id) {
        notificationService.markAsRead(id, currentUserId(), currentRole());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead() {
        Long userId = currentUserId();
        Role role = currentRole();
        notificationService.markAllAsRead(userId, role);
        return ResponseEntity.ok().build();
    }

    private Long currentUserId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return authService.userIdFromEmail(email).orElse(null);
    }

    private Role currentRole() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return authService.roleFromEmail(email).orElse(null);
    }
}
