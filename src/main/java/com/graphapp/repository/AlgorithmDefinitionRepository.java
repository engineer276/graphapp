package com.graphapp.repository;

import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.ApprovalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface AlgorithmDefinitionRepository extends JpaRepository<AlgorithmDefinition, Long> {
    Page<AlgorithmDefinition> findByStatus(ApprovalStatus status, Pageable pageable);

    List<AlgorithmDefinition> findByStatus(ApprovalStatus status);

    long countByStatus(ApprovalStatus status);

    Optional<AlgorithmDefinition> findByBuiltinServiceName(String builtinServiceName);

    List<AlgorithmDefinition> findTop5ByOrderByCreatedAtDesc();

    List<AlgorithmDefinition> findAllByOrderByCreatedAtDesc();

    List<AlgorithmDefinition> findBySubmittedBy(Long submittedBy);

    List<AlgorithmDefinition> findBySource(AlgorithmSource source);

    @Transactional
    void deleteBySource(AlgorithmSource source);
}
