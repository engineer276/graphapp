package com.graphapp.repository;


import com.graphapp.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface GraphRepository extends JpaRepository<Graph, Long> {

    List<Graph> findByNameContainingIgnoreCase(String name);

    List<Graph> findByType(GraphType type);

    @Query("SELECT g FROM Graph g WHERE g.vertexCount BETWEEN :minVertices AND :maxVertices")
    List<Graph> findByVertexCountRange(
            @Param("minVertices") int minVertices,
            @Param("maxVertices") int maxVertices
    );

    @Query("SELECT g FROM Graph g ORDER BY g.createdAt DESC")
    List<Graph> findAllOrderByCreatedAtDesc();

    List<Graph> findByUserIdOrderByCreatedAtDesc(Long userId);
}