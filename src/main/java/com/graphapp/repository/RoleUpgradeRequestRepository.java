package com.graphapp.repository;

import com.graphapp.model.RoleUpgradeRequest;
import com.graphapp.model.UpgradeStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoleUpgradeRequestRepository extends JpaRepository<RoleUpgradeRequest, Long> {

    List<RoleUpgradeRequest> findByStatus(UpgradeStatus status);

    List<RoleUpgradeRequest> findByUserId(Long userId);

    Optional<RoleUpgradeRequest> findTopByUserIdOrderByCreatedAtDesc(Long userId);
}
