package com.graphapp.dto;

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
public class GraphDTO {
    private Long id;
    private String name;
    private GraphType type;
    private boolean weighted;
    private int vertexCount;
    private int edgeCount;
    private List<VertexDTO> vertices;
    private List<EdgeDTO> edges;
    private String createdAt;
}
