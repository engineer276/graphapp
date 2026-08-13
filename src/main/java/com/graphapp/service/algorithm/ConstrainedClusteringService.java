package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.AlgorithmStep;
import com.graphapp.repository.GraphRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConstrainedClusteringService {

    private final GraphRepository graphRepository;

    public AlgorithmResult cluster(Long graphId, Long cannotLinkGraphId) {
        try {
            long start = System.currentTimeMillis();
            com.graphapp.model.Graph graph = graphRepository.findById(graphId)
                    .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));

            // Collect vertex labels from G
            List<String> gLabels = new ArrayList<>();
            for (var v : graph.getVertices()) {
                gLabels.add(v.getLabel());
            }
            Set<String> gLabelSet = new HashSet<>(gLabels);

            // Build must-link constraints from G's edges
            List<String> mustLink = new ArrayList<>();
            for (var edge : graph.getEdges()) {
                String u = edge.getSource().getLabel();
                String v = edge.getTarget().getLabel();
                if (gLabelSet.contains(u) && gLabelSet.contains(v)) {
                    mustLink.add(u + "," + v);
                }
            }

            // Build cannot-link constraints from optional H graph
            List<String> cannotLink = new ArrayList<>();
            if (cannotLinkGraphId != null) {
                com.graphapp.model.Graph hGraph = graphRepository.findById(cannotLinkGraphId)
                        .orElseThrow(() -> new RuntimeException("Graph not found: " + cannotLinkGraphId));
                for (var edge : hGraph.getEdges()) {
                    String u = edge.getSource().getLabel();
                    String v = edge.getTarget().getLabel();
                    if (gLabelSet.contains(u) && gLabelSet.contains(v)) {
                        cannotLink.add(u + "," + v);
                    }
                }
            }

            // Run core algorithm
            List<AlgorithmStep> steps = new ArrayList<>();
            Map<String, String> assignments = clusterAssignments(gLabels, mustLink, cannotLink, steps);

            // Build result: one entry per vertex {vertex, cluster}
            List<Map<String, Object>> result = new ArrayList<>();
            for (String label : gLabels) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("vertex", label);
                entry.put("cluster", assignments.get(label));
                result.add(entry);
            }

            // Statistics
            Set<String> clusters = new HashSet<>(assignments.values());
            Map<String, Object> stats = new HashMap<>();
            stats.put("clusterCount", clusters.size());
            stats.put("vertexCount", gLabels.size());
            stats.put("mustLinkCount", mustLink.size());
            stats.put("cannotLinkCount", cannotLink.size());

            long elapsed = System.currentTimeMillis() - start;

            return AlgorithmResult.builder()
                    .algorithmName("CC++")
                    .executionTimeMs(elapsed)
                    .result(result)
                    .statistics(stats)
                    .steps(steps.isEmpty() ? null : steps)
                    .success(true)
                    .source("BUILTIN")
                    .build();
        } catch (Exception e) {
            log.error("Error running CC++ clustering on graph {}", graphId, e);
            return AlgorithmResult.builder()
                    .algorithmName("CC++")
                    .executionTimeMs(0L)
                    .success(false)
                    .errorMessage(e.getMessage())
                    .source("BUILTIN")
                    .build();
        }
    }

    /**
     * Core Union-Find clustering. Package-private for testing without Spring.
     * Returns label -> root-label map. Constraints items are "u,v" strings.
     * Cannot-link is checked in both directions; union is skipped if pair is forbidden.
     */
    Map<String, String> clusterAssignments(Collection<String> vertices, List<String> mustLink,
                                            List<String> cannotLink) {
        return clusterAssignments(vertices, mustLink, cannotLink, null);
    }

    Map<String, String> clusterAssignments(Collection<String> vertices, List<String> mustLink,
                                            List<String> cannotLink, List<AlgorithmStep> steps) {
        // Init Union-Find: each vertex is its own parent
        Map<String, String> parent = new HashMap<>();
        Map<String, Integer> rank = new HashMap<>();
        for (String v : vertices) {
            parent.put(v, v);
            rank.put(v, 0);
        }

        // Build cannot-link lookup (both directions)
        Set<String> cannotLinkPairs = new HashSet<>();
        for (String constraint : cannotLink) {
            String[] parts = constraint.split(",");
            if (parts.length == 2) {
                String a = parts[0].trim();
                String b = parts[1].trim();
                cannotLinkPairs.add(a + "," + b);
                cannotLinkPairs.add(b + "," + a);
            }
        }

        // Record init step
        if (steps != null) {
            steps.add(AlgorithmStep.builder()
                    .type("INIT")
                    .description("Khởi tạo: mỗi đỉnh là một cụm riêng biệt, tổng cộng " + vertices.size() + " cụm")
                    .build());
        }

        // Apply MUST-LINK unions (skip if pair is in cannot-link)
        for (String constraint : mustLink) {
            String[] parts = constraint.split(",");
            if (parts.length == 2) {
                String u = parts[0].trim();
                String v = parts[1].trim();
                if (parent.containsKey(u) && parent.containsKey(v)) {
                    if (cannotLinkPairs.contains(u + "," + v)) {
                        if (steps != null) {
                            steps.add(AlgorithmStep.builder()
                                    .type("CONSTRAINT")
                                    .description("Cấm gộp " + u + "-" + v + " (CANNOT-LINK)")
                                    .build());
                        }
                    } else {
                        union(parent, rank, u, v);
                        if (steps != null) {
                            steps.add(AlgorithmStep.builder()
                                    .type("MERGE")
                                    .fromNodeId(u)
                                    .toNodeId(v)
                                    .description("Ràng buộc MUST-LINK: gộp " + u + " với " + v)
                                    .build());
                        }
                    }
                }
            }
        }

        // Record remaining cannot-link pairs not in mustLink
        if (steps != null) {
            for (String constraint : cannotLink) {
                String[] parts = constraint.split(",");
                if (parts.length == 2) {
                    String u = parts[0].trim();
                    String v = parts[1].trim();
                    boolean foundInMustLink = false;
                    for (String ml : mustLink) {
                        String[] mlParts = ml.split(",");
                        if (mlParts.length == 2) {
                            String mu = mlParts[0].trim();
                            String mv = mlParts[1].trim();
                            if ((mu.equals(u) && mv.equals(v)) || (mu.equals(v) && mv.equals(u))) {
                                foundInMustLink = true;
                                break;
                            }
                        }
                    }
                    if (!foundInMustLink) {
                        steps.add(AlgorithmStep.builder()
                                .type("CONSTRAINT")
                                .description("Cấm gộp " + u + "-" + v + " (CANNOT-LINK)")
                                .build());
                    }
                }
            }
        }

        // Build assignments
        Map<String, String> assignments = new HashMap<>();
        for (String v : vertices) {
            assignments.put(v, find(parent, v));
        }

        // Record final step
        if (steps != null) {
            Set<String> finalClusters = new HashSet<>(assignments.values());
            steps.add(AlgorithmStep.builder()
                    .type("END")
                    .description("Hoàn tất: " + finalClusters.size() + " cụm")
                    .build());
        }

        return assignments;
    }

    // === Union-Find with path compression + union by rank ===

    private String find(Map<String, String> parent, String x) {
        if (!parent.get(x).equals(x)) {
            parent.put(x, find(parent, parent.get(x)));
        }
        return parent.get(x);
    }

    private void union(Map<String, String> parent, Map<String, Integer> rank, String a, String b) {
        String ra = find(parent, a);
        String rb = find(parent, b);
        if (ra.equals(rb)) return;
        int rankA = rank.get(ra);
        int rankB = rank.get(rb);
        if (rankA < rankB) {
            parent.put(ra, rb);
        } else if (rankA > rankB) {
            parent.put(rb, ra);
        } else {
            parent.put(rb, ra);
            rank.put(ra, rankA + 1);
        }
    }
}
