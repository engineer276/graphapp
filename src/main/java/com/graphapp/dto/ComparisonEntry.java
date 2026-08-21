package com.graphapp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComparisonEntry {

    private String algorithmName;
    private String source;
    private String category;
    private String timeComplexity;
    private String spaceComplexity;
    private Long executionTimeMs;
    private Integer stepCount;
    private Double qualityMetric;
    private String qualityMetricLabel;
    private BetterIs betterIs;
    private String status;
    private String errorMessage;
    private Object result;
}