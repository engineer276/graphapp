package com.graphapp.service;

import com.graphapp.dto.NotificationDTO;
import com.graphapp.model.Role;
import java.util.List;

public interface NotificationService {
    List<NotificationDTO> getUserNotifications(Long userId, Role role);
    long getUnreadCount(Long userId, Role role);
    void markAsRead(Long notificationId, Long userId, Role role);
    void markAllAsRead(Long userId, Role role);
    void createNotification(Long userId, String type, String title, String message, Long relatedId);
    void createRoleNotification(Role role, String type, String title, String message, Long relatedId);
}
