package com.graphapp.service;

import com.graphapp.dto.NotificationDTO;
import com.graphapp.model.Notification;
import com.graphapp.model.Role;
import com.graphapp.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    @Override
    public List<NotificationDTO> getUserNotifications(Long userId, Role role) {
        return notificationRepository.findByUserIdOrTargetRoleOrderByCreatedAtDesc(userId, role)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public long getUnreadCount(Long userId, Role role) {
        return notificationRepository.countByUserIdAndReadFalseOrTargetRoleAndReadFalse(userId, role);
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId, Long userId, Role role) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            boolean owner = n.getUserId() != null && n.getUserId().equals(userId);
            boolean roleTarget = n.getTargetRole() != null && n.getTargetRole().equals(role);
            if (!owner && !roleTarget) {
                throw new RuntimeException("Access denied: notification does not belong to the current user");
            }
            n.setRead(true);
            notificationRepository.save(n);
        });
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId, Role role) {
        notificationRepository.findByUserIdOrTargetRoleOrderByCreatedAtDesc(userId, role)
                .forEach(n -> {
                    if (!n.isRead()) {
                        n.setRead(true);
                        notificationRepository.save(n);
                    }
                });
    }

    @Override
    public void createNotification(Long userId, String type, String title, String message, Long relatedId) {
        Notification notification = Notification.builder()
                .userId(userId)
                .type(type)
                .title(title)
                .message(message)
                .relatedId(relatedId)
                .build();
        notificationRepository.save(notification);
    }

    @Override
    public void createRoleNotification(Role role, String type, String title, String message, Long relatedId) {
        Notification notification = Notification.builder()
                .userId(0L)
                .targetRole(role)
                .type(type)
                .title(title)
                .message(message)
                .relatedId(relatedId)
                .build();
        notificationRepository.save(notification);
    }

    private NotificationDTO toDTO(Notification n) {
        return NotificationDTO.builder()
                .id(n.getId())
                .type(n.getType())
                .title(n.getTitle())
                .message(n.getMessage())
                .relatedId(n.getRelatedId())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
