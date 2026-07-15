package com.graphapp.repository;

import com.graphapp.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public interface AlgorithmExecutionRepository extends JpaRepository<AlgorithmExecution, Long> {

    List<AlgorithmExecution> findByGraph(Graph graph);

    List<AlgorithmExecution> findByAlgorithmName(String algorithmName);

    @Query("SELECT ae FROM AlgorithmExecution ae WHERE ae.graph.id = :graphId ORDER BY ae.createdAt DESC")
    List<AlgorithmExecution> findByGraphIdOrderByCreatedAtDesc(@Param("graphId") Long graphId);

    @Query("SELECT ae FROM AlgorithmExecution ae WHERE ae.algorithmName = :algorithmName ORDER BY ae.executionTimeMs ASC")
    List<AlgorithmExecution> findByAlgorithmNameOrderByExecutionTime(@Param("algorithmName") String algorithmName);
}