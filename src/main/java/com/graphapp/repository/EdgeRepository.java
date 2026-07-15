package com.graphapp.repository;
import com.graphapp.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
@Repository
public interface EdgeRepository extends JpaRepository<Edge, Long> {

    List<Edge> findByGraph(Graph graph);

    @Query("SELECT e FROM Edge e WHERE e.graph.id = :graphId")
    List<Edge> findByGraphId(@Param("graphId") Long graphId);

    @Query("SELECT e FROM Edge e WHERE e.source.label = :sourceLabel AND e.target.label = :targetLabel AND e.graph.id = :graphId")
    Optional<Edge> findBySourceAndTargetAndGraph(
            @Param("sourceLabel") String sourceLabel,
            @Param("targetLabel") String targetLabel,
            @Param("graphId") Long graphId
    );

    long countByGraph(Graph graph);
}