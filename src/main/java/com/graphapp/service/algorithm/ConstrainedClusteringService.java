package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.AlgorithmStep;
import com.graphapp.model.Edge;
import com.graphapp.repository.GraphRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConstrainedClusteringService {

    private final GraphRepository graphRepository;

    public AlgorithmResult cluster(Long graphId, Long cannotLinkGraphId) {
        long start = System.currentTimeMillis();
        try {
            com.graphapp.model.Graph graph = graphRepository.findById(graphId)
                    .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));

            // Collect vertex labels from G (sorted for deterministic ordering)
            List<String> gLabels = new ArrayList<>();
            for (var v : graph.getVertices()) {
                gLabels.add(v.getLabel());
            }
            Collections.sort(gLabels);
            Set<String> gLabelSet = new HashSet<>(gLabels);
            int n = gLabels.size();
            Map<String, Integer> idx = new HashMap<>();
            for (int i = 0; i < n; i++) idx.put(gLabels.get(i), i);

            // Build adjacency matrix for G (must-link)
            double[][] adjG = new double[n][n];
            for (Edge edge : graph.getEdges()) {
                String u = edge.getSource().getLabel();
                String v = edge.getTarget().getLabel();
                if (gLabelSet.contains(u) && gLabelSet.contains(v) && !u.equals(v)) {
                    double w = edge.getWeight() != null ? edge.getWeight() : 1.0;
                    int iu = idx.get(u), iv = idx.get(v);
                    adjG[iu][iv] += w;
                    adjG[iv][iu] += w;
                }
            }

            // Build adjacency matrix for H (cannot-link), if provided
            double[][] adjH = null;
            boolean hasH = false;
            if (cannotLinkGraphId != null) {
                com.graphapp.model.Graph hGraph = graphRepository.findById(cannotLinkGraphId)
                        .orElseThrow(() -> new RuntimeException("Graph not found: " + cannotLinkGraphId));
                adjH = new double[n][n];
                for (Edge edge : hGraph.getEdges()) {
                    String u = edge.getSource().getLabel();
                    String v = edge.getTarget().getLabel();
                    if (gLabelSet.contains(u) && gLabelSet.contains(v) && !u.equals(v)) {
                        double w = edge.getWeight() != null ? edge.getWeight() : 1.0;
                        int iu = idx.get(u), iv = idx.get(v);
                        adjH[iu][iv] += w;
                        adjH[iv][iu] += w;
                    }
                }
                hasH = hasAnyEdge(adjH);
            }

            double[][] output = CcPlusPlusAlgorithm.run(adjG, adjH);
            double[] labels = output[0];
            double[] f = output[1];
            double bestRatio = output[2][0];
            double[] meta = output[3]; // [c0, epsilon, v0]

            List<AlgorithmStep> steps = buildSteps(adjG, adjH, f, bestRatio, gLabels, labels, hasH, meta);

            // Build result: [{vertex, cluster:"0"|"1"}]
            List<Map<String, Object>> result = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("vertex", gLabels.get(i));
                entry.put("cluster", String.valueOf((int) labels[i]));
                result.add(entry);
            }

            // Statistics
            long cluster0 = 0, cluster1 = 0;
            for (double l : labels) { if (l == 0) cluster0++; else cluster1++; }
            Map<String, Object> stats = new HashMap<>();
            stats.put("clusterCount", cluster0 > 0 && cluster1 > 0 ? 2 : 1);
            stats.put("vertexCount", n);
            stats.put("bestCutRatio", bestRatio);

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
                    .executionTimeMs(System.currentTimeMillis() - start)
                    .success(false)
                    .errorMessage(e.getMessage())
                    .source("BUILTIN")
                    .build();
        }
    }

    private List<AlgorithmStep> buildSteps(double[][] adjG, double[][] adjH, double[] f,
                                            double bestRatio, List<String> labels,
                                            double[] clusterLabels, boolean hasH, double[] meta) {
        List<AlgorithmStep> steps = new ArrayList<>();
        int n = labels.size();

        if (hasH) {
            double c0 = meta[0];
            double epsilon = meta[1];
            int v0 = (int) meta[2];
            steps.add(AlgorithmStep.builder()
                    .type("STEP")
                    .description("Bước 1: Tính scaling c0 = " + String.format("%.4f", c0))
                    .build());
            steps.add(AlgorithmStep.builder()
                    .type("STEP")
                    .description("Bước 2: Cân bằng bậc → G̃ (self-loops dương)")
                    .build());
            steps.add(AlgorithmStep.builder()
                    .type("STEP")
                    .description("Bước 3: Thêm self-loop âm ε = " + String.format("%.6f", epsilon) +
                            " tại v0 = " + v0)
                    .build());
        } else {
            steps.add(AlgorithmStep.builder()
                    .type("STEP")
                    .description("Bước 1: Fallback SC — không có đồ thị H, dùng Fiedler vector của G")
                    .build());
        }
        steps.add(AlgorithmStep.builder()
                .type("STEP")
                .description("Bước 4: Xây Laplacian chuẩn hóa L_G và signed Laplacian L_H")
                .build());
        steps.add(AlgorithmStep.builder()
                .type("STEP")
                .description("Bước 5: Giải generalized eigenvalue (Cholesky) → eigenvector f")
                .build());
        steps.add(AlgorithmStep.builder()
                .type("STEP")
                .description("Bước 6: Sweep-set → partition tối ưu, cut ratio = " +
                        String.format("%.6f", bestRatio))
                .build());

        for (int i = 0; i < n; i++) {
            int community = (int) clusterLabels[i];
            steps.add(AlgorithmStep.builder()
                    .type("ASSIGN_COMMUNITY")
                    .nodeId(labels.get(i))
                    .data(Map.of("community", community))
                    .build());
        }

        return steps;
    }

    private static boolean hasAnyEdge(double[][] adj) {
        for (double[] row : adj)
            for (double v : row)
                if (v > 0) return true;
        return false;
    }
}
