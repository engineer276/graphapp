package com.graphapp.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "graphs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Graph {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "user_id")
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GraphType type;

    @Column(name = "model_type")
    @Enumerated(EnumType.STRING)
    private GraphModelType modelType;

    @Column(name = "layout_style")
    private String layoutStyle;

    @Column(nullable = false)
    private boolean weighted;

    @Column(name = "vertex_count")
    private int vertexCount;

    @Column(name = "edge_count")
    private int edgeCount;

    @OneToMany(mappedBy = "graph", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Vertex> vertices = new ArrayList<>();

    @OneToMany(mappedBy = "graph", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Edge> edges = new ArrayList<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updateCounts();
    }

    @PreUpdate
    protected void onUpdate() {
        updateCounts();
    }

    private void updateCounts() {
        this.vertexCount = vertices != null ? vertices.size() : 0;
        this.edgeCount = edges != null ? edges.size() : 0;
    }

    public void addVertex(Vertex vertex) {
        vertices.add(vertex);
        vertex.setGraph(this);
    }

    public void addEdge(Edge edge) {
        edges.add(edge);
        edge.setGraph(this);
    }
}