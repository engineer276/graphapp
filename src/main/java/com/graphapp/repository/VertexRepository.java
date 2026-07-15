package com.graphapp.repository;
import com.graphapp.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
@Repository
public interface VertexRepository extends JpaRepository<Vertex, Long> {

    List<Vertex> findByGraph(Graph graph);

    Optional<Vertex> findByGraphAndLabel(Graph graph, String label);

    @Query("SELECT v FROM Vertex v WHERE v.graph.id = :graphId")
    List<Vertex> findByGraphId(@Param("graphId") Long graphId);

    boolean existsByGraphAndLabel(Graph graph, String label);
}
