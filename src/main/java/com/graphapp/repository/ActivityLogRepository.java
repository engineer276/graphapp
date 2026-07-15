package com.graphapp.repository;

import com.graphapp.model.ActivityAction;
import com.graphapp.model.ActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findTop10ByOrderByCreatedAtDesc();

    long countByAction(ActivityAction action);

    long countByActionAndCreatedAtBetween(ActivityAction action, LocalDateTime start, LocalDateTime end);

    Page<ActivityLog> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}
