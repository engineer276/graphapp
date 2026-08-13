package com.graphapp.dto;


import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.graphapp.model.GraphModelType;
import com.graphapp.model.GraphType;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GraphGenerationRequest {

    private String name;

    @NotNull(message = "Graph type is required")
    private GraphType type;

    @Min(value = 2, message = "Minimum 2 vertices required")
    @Max(value = 10000, message = "Maximum 10000 vertices allowed")
    private int vertexCount;

    @Min(value = 1, message = "Minimum 1 edge required")
    @Max(value = 50000, message = "Maximum 50000 edges allowed")
    private int edgeCount;

    private boolean weighted = false;

    @DecimalMin(value = "0.1", message = "Minimum weight is 0.1")
    private Double minWeight = 1.0;

    @DecimalMax(value = "1000.0", message = "Maximum weight is 1000.0")
    private Double maxWeight = 10.0;

    private boolean connected = true;

    private GraphModelType modelType = GraphModelType.RANDOM;

    private String layoutStyle;

    private Boolean constraintProgramming = false;

    private List<String> constraintTypes = List.of("all-diff", "less-than", "greater-than");
}
