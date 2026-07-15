package com.graphapp.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlgorithmExecuteRequest {

    @NotNull(message = "Algorithm ID is required")
    private Long algorithmId;

    @NotNull(message = "Graph ID is required")
    private Long graphId;

    private String sourceVertex;
    private String targetVertex;

    private Map<String, Object> parameters;
}
