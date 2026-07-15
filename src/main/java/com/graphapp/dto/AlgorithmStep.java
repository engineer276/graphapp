package com.graphapp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlgorithmStep {
    private String type;
    private String nodeId;
    private String fromNodeId;
    private String toNodeId;
    private Double weight;
    private Map<String, Object> data;
    private String description;
}
