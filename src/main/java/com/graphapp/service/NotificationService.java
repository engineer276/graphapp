package com.graphapp.service;

import com.graphapp.dto.NotificationDTO;
import java.util.List;

public interface NotificationService {
    List<NotificationDTO> getUserNotifications(Long userId);
    long getUnreadCount(Long userId);
    void markAsRead(Long notificationId);
    void markAllAsRead(Long userId);
    void createNotification(Long userId, String type, String title, String message, Long relatedId);
}
