package com.graphapp.dto;

import jakarta.validation.constraints.NotNull;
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
public class AlgorithmRequest {

    @NotNull(message = "Graph ID is required")
    private Long graphId;

    private String sourceVertex;
    private String targetVertex;

    // For comparison
    private List<String> algorithmNames;

    // Additional parameters
    private Map<String, Object> parameters;
}
