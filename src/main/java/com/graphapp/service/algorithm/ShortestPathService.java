package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.Graph;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.GraphPath;
import org.jgrapht.alg.interfaces.AStarAdmissibleHeuristic;
import org.jgrapht.alg.shortestpath.*;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShortestPathService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    /* =========================
       D I J K S T R A
       ========================= */
    public AlgorithmResult dijkstra(Long graphId, String source, String target) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            long startTime = System.currentTimeMillis();

            DijkstraShortestPath<String, DefaultWeightedEdge> algorithm =
                    new DijkstraShortestPath<>(jgraph);

            GraphPath<String, DefaultWeightedEdge> path =
                    algorithm.getPath(source, target);

            long executionTime = System.currentTimeMillis() - startTime;

            if (path == null) {
                return buildErrorResult(
                        "Dijkstra",
                        "No path exists between " + source + " and " + target
                );
            }

            return AlgorithmResult.builder()
                    .algorithmName("Dijkstra")
                    .executionTimeMs(executionTime)
                    .path(path.getVertexList())
                    .totalWeight(path.getWeight())
                    .statistics(buildPathStatistics(path))
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing Dijkstra", e);
            return buildErrorResult("Dijkstra", e.getMessage());
        }
    }

    /* =========================
       B E L L M A N – F O R D
       ========================= */
    public AlgorithmResult bellmanFord(Long graphId, String source, String target) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            long startTime = System.currentTimeMillis();

            BellmanFordShortestPath<String, DefaultWeightedEdge> algorithm =
                    new BellmanFordShortestPath<>(jgraph);

            GraphPath<String, DefaultWeightedEdge> path =
                    algorithm.getPath(source, target);

            long executionTime = System.currentTimeMillis() - startTime;

            if (path == null) {
                return buildErrorResult(
                        "Bellman-Ford",
                        "No path exists between " + source + " and " + target
                );
            }

            Map<String, Object> stats = buildPathStatistics(path);
            stats.put("supportsNegativeWeights", true);

            return AlgorithmResult.builder()
                    .algorithmName("Bellman-Ford")
                    .executionTimeMs(executionTime)
                    .path(path.getVertexList())
                    .totalWeight(path.getWeight())
                    .statistics(stats)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing Bellman-Ford", e);
            return buildErrorResult("Bellman-Ford", e.getMessage());
        }
    }

    /* =========================
       A *
       ========================= */
    public AlgorithmResult aStar(Long graphId, String source, String target) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            // ---- Build heuristic (FIXED) ----
            AStarAdmissibleHeuristic<String> heuristic =
                    buildMinEdgeTimesMinHopsHeuristic(jgraph, target);

            long startTime = System.currentTimeMillis();

            AStarShortestPath<String, DefaultWeightedEdge> algorithm =
                    new AStarShortestPath<>(jgraph, heuristic);

            GraphPath<String, DefaultWeightedEdge> path =
                    algorithm.getPath(source, target);

            long executionTime = System.currentTimeMillis() - startTime;

            if (path == null) {
                return buildErrorResult(
                        "A*",
                        "No path exists between " + source + " and " + target
                );
            }

            Map<String, Object> stats = buildPathStatistics(path);
            stats.put("heuristicUsed", "min-edge-weight × min-hops-to-goal");
            stats.put("admissible", true);

            return AlgorithmResult.builder()
                    .algorithmName("A*")
                    .executionTimeMs(executionTime)
                    .path(path.getVertexList())
                    .totalWeight(path.getWeight())
                    .statistics(stats)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing A*", e);
            return buildErrorResult("A*", e.getMessage());
        }
    }

    /* =========================
       C O M P A R E
       ========================= */
    public List<AlgorithmResult> compareAll(Long graphId, String source, String target) {
        return List.of(
                dijkstra(graphId, source, target),
                bellmanFord(graphId, source, target),
                aStar(graphId, source, target)
        );
    }

    /* =========================
       H E L P E R S
       ========================= */
    private Graph getGraph(Long graphId) {
        return graphRepository.findById(graphId)
                .orElseThrow(() ->
                        new RuntimeException("Graph not found with id: " + graphId));
    }

    private AlgorithmResult buildErrorResult(String algorithmName, String errorMessage) {
        return AlgorithmResult.builder()
                .algorithmName(algorithmName)
                .success(false)
                .errorMessage(errorMessage)
                .source("BUILTIN")
                .build();
    }

    private Map<String, Object> buildPathStatistics(GraphPath<String, DefaultWeightedEdge> path) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("pathLength", path.getLength());
        stats.put("totalWeight", path.getWeight());
        stats.put("verticesVisited", path.getVertexList().size());
        stats.put("edgesUsed", path.getEdgeList().size());
        return stats;
    }

    /* =========================
       A* HEURISTIC (CORRECT)
       ========================= */
    private AStarAdmissibleHeuristic<String> buildMinEdgeTimesMinHopsHeuristic(
            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph,
            String target) {

        // 1. Minimum edge weight (allow zero-weight edges — must be ≥0 for admissibility)
        double minEdgeWeight = jgraph.edgeSet().stream()
                .mapToDouble(jgraph::getEdgeWeight)
                .filter(w -> w >= 0)
                .min()
                .orElse(0.0);

        // 2. Minimum hops from every node to target (BFS)
        Map<String, Integer> minHops = computeMinHopsToTarget(jgraph, target);

        return (v, t) -> {
            int hops = minHops.getOrDefault(v, Integer.MAX_VALUE);
            if (hops == Integer.MAX_VALUE) {
                return Double.POSITIVE_INFINITY;
            }
            return minEdgeWeight * hops;
        };
    }

    /**
     * BFS (unweighted) to compute minimum hops to target
     */
    private Map<String, Integer> computeMinHopsToTarget(
            org.jgrapht.Graph<String, DefaultWeightedEdge> graph,
            String target) {

        Map<String, Integer> distance = new HashMap<>();
        Queue<String> queue = new ArrayDeque<>();

        distance.put(target, 0);
        queue.add(target);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            int currentDist = distance.get(current);

            for (DefaultWeightedEdge edge : graph.edgesOf(current)) {
                String neighbor = graph.getEdgeSource(edge).equals(current)
                        ? graph.getEdgeTarget(edge)
                        : graph.getEdgeSource(edge);

                if (!distance.containsKey(neighbor)) {
                    distance.put(neighbor, currentDist + 1);
                    queue.add(neighbor);
                }
            }
        }
        return distance;
    }
}