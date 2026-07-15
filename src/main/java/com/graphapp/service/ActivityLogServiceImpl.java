package com.graphapp.service;

import com.graphapp.model.ActivityAction;
import com.graphapp.model.ActivityLog;
import com.graphapp.repository.ActivityLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivityLogServiceImpl implements ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    @Override
    public ActivityLog log(ActivityAction action, Long userId, String entityType, Long entityId, String details) {
        ActivityLog log = ActivityLog.builder()
                .action(action)
                .userId(userId)
                .entityType(entityType)
                .entityId(entityId)
                .details(details)
                .build();
        return activityLogRepository.save(log);
    }

    @Override
    public List<ActivityLog> findRecent() {
        return activityLogRepository.findTop10ByOrderByCreatedAtDesc();
    }

    @Override
    public long countByAction(ActivityAction action) {
        return activityLogRepository.countByAction(action);
    }

    @Override
    public long countByActionAndDateRange(ActivityAction action, LocalDateTime start, LocalDateTime end) {
        return activityLogRepository.countByActionAndCreatedAtBetween(action, start, end);
    }

    @Override
    public Page<ActivityLog> findByUserId(Long userId, Pageable pageable) {
        return activityLogRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }
}
