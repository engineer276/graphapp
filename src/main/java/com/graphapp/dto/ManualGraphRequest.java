package com.graphapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.graphapp.model.GraphType;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ManualGraphRequest {

    @NotBlank(message = "Graph name is required")
    private String name;

    @NotNull(message = "Graph type is required")
    private GraphType type;

    private boolean weighted = false;

    @NotEmpty(message = "Vertices list cannot be empty")
    private List<VertexDTO> vertices;

    @NotEmpty(message = "Edges list cannot be empty")
    private List<EdgeDTO> edges;
}
