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
public class ClusterResult {
    private Long graphId;
    private int clusterCount;
    private Map<Long, Integer> nodeClusters;
    private Map<Integer, Integer> clusterSizes;
}
