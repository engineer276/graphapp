package com.graphapp.dto;

import com.graphapp.model.VisualizationType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlgorithmResult {
    private String algorithmName;
    private Long executionTimeMs;
    private Object result;
    private Map<String, Object> statistics;
    private List<String> path;
    private Double totalWeight;
    private boolean success;
    private String errorMessage;

    private List<AlgorithmStep> steps;
    private String complexity;
    private String source;
    private VisualizationType visualizationType;
}
