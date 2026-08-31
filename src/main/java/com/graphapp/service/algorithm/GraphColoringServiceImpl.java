package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.AlgorithmStep;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultEdge;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class GraphColoringServiceImpl implements GraphColoringService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    @Override
    public AlgorithmResult color(Long graphId) {
        return color(graphId, null);
    }

    // ponytail: backtracking M-coloring is O(m^V) — NP-complete. Cap the vertex count,
    // beyond which we silently fall back to the greedy (Welsh-Powell) coloring.
    private static final int BACKTRACK_MAX_VERTICES = 64;

    @Override
    public AlgorithmResult color(Long graphId, Integer m) {
        long start = System.currentTimeMillis();
        try {
            com.graphapp.model.Graph graph = graphRepository.findById(graphId)
                    .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));
            Graph<String, DefaultEdge> g = converter.toSimpleGraph(graph);

            boolean useBacktracking = m != null && m >= 1 && g.vertexSet().size() <= BACKTRACK_MAX_VERTICES;
            Map<String, Integer> coloring;
            List<AlgorithmStep> steps = new ArrayList<>();

            if (useBacktracking) {
                coloring = colorGraph(g, m, steps);
                if (coloring == null) {
                    return AlgorithmResult.builder()
                            .algorithmName("M-Coloring (Backtracking)")
                            .executionTimeMs(System.currentTimeMillis() - start)
                            .result(new ArrayList<>())
                            .statistics(Map.of("colorable", false, "m", m, "vertexCount", g.vertexSet().size()))
                            .steps(steps)
                            .success(true)
                            .source("BUILTIN")
                            .build();
                }
            } else {
                coloring = colorGraph(g, steps);
            }

            List<Map<String, Object>> result = new ArrayList<>();
            for (Map.Entry<String, Integer> e : coloring.entrySet()) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("vertex", e.getKey());
                entry.put("color", e.getValue());
                result.add(entry);
            }

            Map<String, Object> stats = new HashMap<>();
            stats.put("colorCount", new HashSet<>(coloring.values()).size());
            stats.put("vertexCount", coloring.size());
            stats.put("colorable", true);
            if (m != null) {
                if (useBacktracking) {
                    stats.put("m", m);
                } else {
                    stats.put("requestedM", m);
                    stats.put("approximated", true);
                }
            } else if (g.vertexSet().size() <= BACKTRACK_MAX_VERTICES) {
                stats.put("chromaticNumber", chromaticNumber(g));
            }

            return AlgorithmResult.builder()
                    .algorithmName(useBacktracking ? "M-Coloring (Backtracking)" : "Bounded-Degree Graph Coloring")
                    .executionTimeMs(System.currentTimeMillis() - start)
                    .result(result)
                    .statistics(stats)
                    .steps(steps.isEmpty() ? null : steps)
                    .success(true)
                    .source("BUILTIN")
                    .build();
        } catch (Exception e) {
            log.error("Error coloring graph {}", graphId, e);
            return AlgorithmResult.builder()
                    .algorithmName("Bounded-Degree Graph Coloring")
                    .executionTimeMs(System.currentTimeMillis() - start)
                    .success(false)
                    .errorMessage(e.getMessage())
                    .source("BUILTIN")
                    .build();
        }
    }

    Map<String, Integer> colorGraph(Graph<String, DefaultEdge> g) {
        return colorGraph(g, null);
    }

    // Greedy (Welsh-Powell) coloring, optionally recording one ASSIGN_COLOR step per vertex
    // so the frontend can animate the assignment sequence (steps == null = silent).
    Map<String, Integer> colorGraph(Graph<String, DefaultEdge> g, List<AlgorithmStep> steps) {
        Map<String, Integer> color = new HashMap<>();
        List<String> order = new ArrayList<>(g.vertexSet());
        order.sort((a, b) -> Integer.compare(g.degreeOf(b), g.degreeOf(a)));

        for (String v : order) {
            Set<Integer> used = new HashSet<>();
            for (DefaultEdge e : g.edgesOf(v)) {
                Integer c = color.get(JGraphTConverter.other(g, v, e));
                if (c != null) {
                    used.add(c);
                }
            }
            int c = 0;
            while (used.contains(c)) {
                c++;
            }
            color.put(v, c);
            if (steps != null) {
                steps.add(AlgorithmStep.builder()
                        .type("ASSIGN_COLOR")
                        .nodeId(v)
                        .data(Map.of("color", c))
                        .description("Gán màu " + c + " cho đỉnh " + v)
                        .build());
            }
        }
        return color;
    }

    Map<String, Integer> colorGraph(Graph<String, DefaultEdge> g, int m) {
        return colorGraph(g, m, null);
    }

    // Backtracking M-coloring (GFG: https://www.geeksforgeeks.org/m-coloring-problem-backtracking-5/).
    // Returns null when no valid coloring with m colors exists. Records ASSIGN_COLOR/BACKTRACK
    // steps into the optional list (null to skip recording).
    Map<String, Integer> colorGraph(Graph<String, DefaultEdge> g, int m, List<AlgorithmStep> steps) {
        Map<String, Integer> color = new HashMap<>();
        List<String> order = new ArrayList<>(g.vertexSet());
        // ponytail: try highest-degree vertices first — prunes the search hard on real graphs
        order.sort((a, b) -> Integer.compare(g.degreeOf(b), g.degreeOf(a)));
        return canColor(0, order, g, m, color, steps) ? color : null;
    }

    private boolean canColor(int idx, List<String> order, Graph<String, DefaultEdge> g, int m,
                             Map<String, Integer> color, List<AlgorithmStep> steps) {
        if (idx == order.size()) {
            return true;
        }
        String vertex = order.get(idx);
        for (int c = 0; c < m; c++) {
            if (isSafe(g, vertex, c, color)) {
                color.put(vertex, c);
                if (steps != null) {
                    steps.add(AlgorithmStep.builder()
                            .type("ASSIGN_COLOR")
                            .nodeId(vertex)
                            .data(Map.of("color", c))
                            .description("Gán màu " + c + " cho đỉnh " + vertex)
                            .build());
                }
                if (canColor(idx + 1, order, g, m, color, steps)) {
                    return true;
                }
                color.remove(vertex);
                if (steps != null) {
                    steps.add(AlgorithmStep.builder()
                            .type("BACKTRACK")
                            .nodeId(vertex)
                            .description("Quay lui: thử màu khác cho đỉnh " + vertex)
                            .build());
                }
            }
        }
        return false;
    }

    private boolean isSafe(Graph<String, DefaultEdge> g, String vertex, int c, Map<String, Integer> color) {
        for (DefaultEdge e : g.edgesOf(vertex)) {
            Integer other = color.get(JGraphTConverter.other(g, vertex, e));
            if (other != null && other == c) {
                return false;
            }
        }
        return true;
    }

    int chromaticNumber(Graph<String, DefaultEdge> g) {
        int upperBound = new HashSet<>(colorGraph(g).values()).size();
        for (int m = 1; m < upperBound; m++) {
            if (colorGraph(g, m) != null) {
                return m;
            }
        }
        return upperBound;
    }

}
