package com.graphapp.service;

import com.graphapp.model.ActivityAction;
import com.graphapp.model.ActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

public interface ActivityLogService {
    ActivityLog log(ActivityAction action, Long userId, String entityType, Long entityId, String details);

    List<ActivityLog> findRecent();

    long countByAction(ActivityAction action);

    long countByActionAndDateRange(ActivityAction action, LocalDateTime start, LocalDateTime end);

    Page<ActivityLog> findByUserId(Long userId, Pageable pageable);
}
