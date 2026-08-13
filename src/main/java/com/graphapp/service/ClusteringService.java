package com.graphapp.service;

import com.graphapp.dto.ClusterResult;
import com.graphapp.model.Edge;
import com.graphapp.model.Graph;
import com.graphapp.model.Vertex;
import com.graphapp.repository.GraphRepository;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class ClusteringService {

    private final GraphRepository graphRepository;

    public ClusteringService(GraphRepository graphRepository) {
        this.graphRepository = graphRepository;
    }

    public ClusterResult cluster(Long graphId) {
        Graph graph = graphRepository.findById(graphId)
                .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));

        List<Vertex> vertices = graph.getVertices();
        List<Edge> edges = graph.getEdges();

        Map<Long, Map<Long, Double>> adj = new HashMap<>();
        for (Vertex v : vertices) {
            adj.put(v.getId(), new HashMap<>());
        }
        for (Edge e : edges) {
            long src = e.getSource().getId();
            long tgt = e.getTarget().getId();
            double weight = e.getWeight() != null ? e.getWeight() : 1.0;
            if (weight > 0) {
                adj.get(src).put(tgt, weight);
                adj.get(tgt).put(src, weight);
            }
        }

        Map<Long, Integer> nodeClusters = new HashMap<>();
        int clusterCount = vertices.size();
        for (int i = 0; i < vertices.size(); i++) {
            nodeClusters.put(vertices.get(i).getId(), i);
        }

        int targetClusters = (int) Math.ceil(Math.sqrt(vertices.size()));
        while (clusterCount > targetClusters) {
            double minDist = Double.MAX_VALUE;
            int mergeA = -1, mergeB = -1;
            Set<Integer> clusterIds = new HashSet<>(nodeClusters.values());
            List<Integer> clusterList = new ArrayList<>(clusterIds);

            for (int i = 0; i < clusterList.size(); i++) {
                for (int j = i + 1; j < clusterList.size(); j++) {
                    double dist = clusterDistance(clusterList.get(i), clusterList.get(j), nodeClusters, adj);
                    if (dist < minDist) {
                        minDist = dist;
                        mergeA = clusterList.get(i);
                        mergeB = clusterList.get(j);
                    }
                }
            }
            if (mergeA == -1) break;

            for (Map.Entry<Long, Integer> entry : nodeClusters.entrySet()) {
                if (entry.getValue() == mergeB) {
                    entry.setValue(mergeA);
                }
            }
            clusterCount--;
        }

        Map<Integer, Integer> clusterSizes = new HashMap<>();
        for (int cid : nodeClusters.values()) {
            clusterSizes.merge(cid, 1, Integer::sum);
        }

        return ClusterResult.builder()
                .graphId(graphId)
                .clusterCount(clusterCount)
                .nodeClusters(nodeClusters)
                .clusterSizes(clusterSizes)
                .build();
    }

    private double clusterDistance(int c1, int c2, Map<Long, Integer> nodeClusters,
                                   Map<Long, Map<Long, Double>> adj) {
        double minDist = Double.MAX_VALUE;
        for (Map.Entry<Long, Integer> e1 : nodeClusters.entrySet()) {
            if (e1.getValue() != c1) continue;
            Map<Long, Double> neighbors = adj.get(e1.getKey());
            if (neighbors == null) continue;
            for (Map.Entry<Long, Integer> e2 : nodeClusters.entrySet()) {
                if (e2.getValue() != c2) continue;
                Double w = neighbors.get(e2.getKey());
                if (w != null && w > 0) {
                    double dist = 1.0 / w;
                    if (dist < minDist) minDist = dist;
                }
            }
        }
        return minDist;
    }
}
