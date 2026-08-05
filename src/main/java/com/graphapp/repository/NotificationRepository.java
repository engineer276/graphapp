package com.graphapp.repository;

import com.graphapp.model.Notification;
import com.graphapp.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndReadFalse(Long userId);

    /** Personal notifications for userId plus role-wide broadcasts for role. */
    List<Notification> findByUserIdOrTargetRoleOrderByCreatedAtDesc(Long userId, Role targetRole);
    long countByUserIdAndReadFalseOrTargetRoleAndReadFalse(Long userId, Role targetRole);
}
