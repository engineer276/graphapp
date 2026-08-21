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
public class ComparisonRequest {

    @NotNull(message = "Graph ID is required")
    private Long graphId;

    @NotNull(message = "Category is required")
    private String category;

    private List<String> slugs;

    private List<Long> algorithmIds;

    private String sourceVertex;
    private String targetVertex;

    private Map<String, Object> parameters;
}