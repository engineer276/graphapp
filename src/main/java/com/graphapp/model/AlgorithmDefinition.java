package com.graphapp.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "algorithm_definitions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlgorithmDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false)
    private AlgorithmSource source;

    @Column(name = "builtin_service_name", unique = true)
    private String builtinServiceName;

    @Enumerated(EnumType.STRING)
    @Column(name = "language")
    private Language language;

    @Column(name = "source_code", columnDefinition = "TEXT")
    private String sourceCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "test_cases", columnDefinition = "JSON")
    private List<TestCase> testCases;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String category;

    @Enumerated(EnumType.STRING)
    @Column(name = "visualization_type")
    private VisualizationType visualizationType;

    @Column(name = "time_complexity")
    private String timeComplexity;

    @Column(name = "space_complexity")
    private String spaceComplexity;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "supported_graph_types", columnDefinition = "JSON")
    private List<String> supportedGraphTypes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "input_parameters", columnDefinition = "JSON")
    private List<InputParameter> inputParameters;

    @Column(name = "processing_logic", columnDefinition = "TEXT")
    private String processingLogic;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "visualization_config", columnDefinition = "JSON")
    private Map<String, Object> visualizationConfig;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApprovalStatus status;

    @Column(name = "submitted_by")
    private Long submittedBy;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "review_feedback", columnDefinition = "TEXT")
    private String reviewFeedback;

    @Column(name = "quality_rating")
    private Integer qualityRating;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) status = ApprovalStatus.DRAFT;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
