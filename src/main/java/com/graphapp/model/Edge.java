package com.graphapp.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "edges")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Edge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "graph_id", nullable = false)
    @JsonIgnore
    private Graph graph;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "source_vertex_id", nullable = false)
    private Vertex source;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "target_vertex_id", nullable = false)
    private Vertex target;

    @Column(nullable = false)
    private Double weight = 1.0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "constraint_data", columnDefinition = "JSON")
    private Map<String, Object> constraintData;

    @Override
    public String toString() {
        return String.format("%s -> %s (%.2f)",
                source.getLabel(),
                target.getLabel(),
                weight);
    }
}