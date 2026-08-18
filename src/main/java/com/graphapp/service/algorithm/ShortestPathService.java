package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.AlgorithmStep;
import com.graphapp.model.Graph;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.Graphs;
import org.jgrapht.alg.interfaces.AStarAdmissibleHeuristic;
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

            if (!jgraph.containsVertex(source) || !jgraph.containsVertex(target)) {
                throw new IllegalArgumentException("Graph must contain the source and target vertices");
            }

            long startTime = System.currentTimeMillis();

            // ---- Manual Dijkstra (priority queue) with step tracking ----
            PriorityQueue<Map.Entry<String, Double>> heap = new PriorityQueue<>(
                    Comparator.comparingDouble(Map.Entry::getValue));
            Map<String, Double> dist = new HashMap<>();
            Map<String, String> parent = new HashMap<>();
            Set<String> settled = new HashSet<>();
            LinkedHashSet<String> seen = new LinkedHashSet<>();
            List<String> settledOrder = new ArrayList<>();
            dist.put(source, 0.0);
            seen.add(source);
            heap.add(new AbstractMap.SimpleEntry<>(source, 0.0));

            List<AlgorithmStep> steps = new ArrayList<>();
            steps.add(AlgorithmStep.builder()
                    .type("START")
                    .nodeId(source)
                    .data(Map.of("stepNumber", 1))
                    .description("Bước 1: Bắt đầu từ " + source + " (khoảng cách 0)")
                    .build());

            boolean targetReached = false;
            while (!heap.isEmpty()) {
                Map.Entry<String, Double> entry = heap.poll();
                String v = entry.getKey();
                if (settled.contains(v)) {
                    continue; // stale heap entry (better distance found later)
                }
                settled.add(v);
                settledOrder.add(v);

                if (v.equals(target)) {
                    targetReached = true;
                    break;
                }

                // Frontier = discovered but not yet settled (queue state at visit time)
                List<String> frontier = new ArrayList<>();
                for (String u : seen) {
                    if (!settled.contains(u)) {
                        frontier.add(u);
                    }
                }

                if (!v.equals(source) && steps.size() < MAX_STEP_RECORDS) {
                    Map<String, Object> data = new HashMap<>();
                    data.put("stepNumber", steps.size() + 1);
                    data.put("frontier", frontier);
                    steps.add(AlgorithmStep.builder()
                            .type("VISIT")
                            .nodeId(v)
                            .fromNodeId(parent.get(v))
                            .toNodeId(v)
                            .weight(dist.get(v))
                            .data(data)
                            .description("Bước " + (steps.size() + 1) + ": " + parent.get(v) + " → " + v)
                            .build());
                }

                // Relax outgoing edges
                double vDist = dist.get(v);
                for (DefaultWeightedEdge e : jgraph.outgoingEdgesOf(v)) {
                    String u = Graphs.getOppositeVertex(jgraph, e, v);
                    double w = jgraph.getEdgeWeight(e);
                    if (w < 0.0) {
                        throw new IllegalArgumentException("Negative edge weight not allowed");
                    }
                    double newDist = vDist + w;
                    if (!dist.containsKey(u) || newDist < dist.get(u)) {
                        dist.put(u, newDist);
                        parent.put(u, v);
                        heap.add(new AbstractMap.SimpleEntry<>(u, newDist));
                        seen.add(u);
                    }
                }
            }

            if (!targetReached) {
                return buildErrorResult(
                        "Dijkstra",
                        "No path exists between " + source + " and " + target
                );
            }

            // Reconstruct path from parent map
            List<String> pathList = new ArrayList<>();
            for (String v = target; v != null; v = parent.get(v)) {
                pathList.add(v);
            }
            Collections.reverse(pathList);

            long executionTime = System.currentTimeMillis() - startTime;

            Map<String, Object> stats = new HashMap<>();
            stats.put("pathLength", pathList.size() - 1);
            stats.put("totalWeight", dist.get(target));
            stats.put("verticesVisited", pathList.size());
            stats.put("edgesUsed", pathList.size() - 1);
            stats.put("visitedCount", settledOrder.size());
            stats.put("vertices", jgraph.vertexSet().size());
            stats.put("edges", jgraph.edgeSet().size());
            stats.put("startVertex", source);
            stats.put("traversalOrder", settledOrder);
            stats.put("stepsTruncated", steps.size() >= MAX_STEP_RECORDS);

            return AlgorithmResult.builder()
                    .algorithmName("Dijkstra")
                    .executionTimeMs(executionTime)
                    .path(pathList)
                    .totalWeight(dist.get(target))
                    .statistics(stats)
                    .steps(steps)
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
    private static final int MAX_STEP_RECORDS = 500;

    public AlgorithmResult bellmanFord(Long graphId, String source, String target) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            long startTime = System.currentTimeMillis();

            // ---- Manual Bellman-Ford (V-1 relax passes) with step tracking ----
            Map<String, Double> dist = new HashMap<>();
            Map<String, String> parent = new HashMap<>();
            for (String v : jgraph.vertexSet()) {
                dist.put(v, Double.POSITIVE_INFINITY);
            }
            dist.put(source, 0.0);

            List<AlgorithmStep> steps = new ArrayList<>();
            List<String> discoveredOrder = new ArrayList<>();
            discoveredOrder.add(source);

            steps.add(AlgorithmStep.builder()
                    .type("START")
                    .nodeId(source)
                    .data(Map.of("stepNumber", 1))
                    .description("Bước 1: Bắt đầu từ " + source + " (khoảng cách 0)")
                    .build());

            int pass = 1;
            for (; pass <= jgraph.vertexSet().size() - 1; pass++) {
                boolean updated = false;
                List<String> updatedVerts = new ArrayList<>();
                for (DefaultWeightedEdge edge : jgraph.edgeSet()) {
                    String u = jgraph.getEdgeSource(edge);
                    String v = jgraph.getEdgeTarget(edge);
                    double w = jgraph.getEdgeWeight(edge);
                    if (dist.get(u) + w < dist.get(v)) {
                        dist.put(v, dist.get(u) + w);
                        parent.put(v, u);
                        updated = true;
                        if (!updatedVerts.contains(v)) {
                            updatedVerts.add(v);
                        }
                        if (Double.isFinite(dist.get(v)) && !discoveredOrder.contains(v)) {
                            discoveredOrder.add(v);
                        }
                    }
                    // undirected: edge is bidirectional — relax reverse too
                    if (jgraph.getType().isUndirected() && dist.get(v) + w < dist.get(u)) {
                        dist.put(u, dist.get(v) + w);
                        parent.put(u, v);
                        updated = true;
                        if (!updatedVerts.contains(u)) {
                            updatedVerts.add(u);
                        }
                        if (Double.isFinite(dist.get(u)) && !discoveredOrder.contains(u)) {
                            discoveredOrder.add(u);
                        }
                    }
                }
                if (!updated) {
                    pass--; // converged early — this pass did nothing
                    break;
                }
                if (steps.size() < MAX_STEP_RECORDS) {
                    Map<String, Object> data = new HashMap<>();
                    data.put("stepNumber", steps.size() + 1);
                    data.put("updated", updatedVerts);
                    data.put("nodeIds", updatedVerts); // frontend highlight keys
                    steps.add(AlgorithmStep.builder()
                            .type("ITERATION")
                            .data(data)
                            .description("Vòng lặp " + pass + ": cập nhật " + updatedVerts.size() + " đỉnh")
                            .build());
                }
            }

            // Negative cycle detection: if the last allowed pass still relaxed an edge
            if (pass > jgraph.vertexSet().size() - 1 && anyEdgeRelaxable(jgraph, dist)) {
                return buildErrorResult("Bellman-Ford", "Graph contains a negative weight cycle");
            }

            if (Double.isInfinite(dist.getOrDefault(target, Double.POSITIVE_INFINITY))) {
                return buildErrorResult(
                        "Bellman-Ford",
                        "No path exists between " + source + " and " + target
                );
            }

            // Reconstruct path from parent map
            List<String> pathList = new ArrayList<>();
            for (String v = target; v != null; v = parent.get(v)) {
                pathList.add(v);
                if (pathList.size() > jgraph.vertexSet().size()) {
                    return buildErrorResult("Bellman-Ford", "Graph contains a negative weight cycle");
                }
            }
            Collections.reverse(pathList);

            long executionTime = System.currentTimeMillis() - startTime;

            Map<String, Object> stats = new HashMap<>();
            stats.put("pathLength", pathList.size() - 1);
            stats.put("totalWeight", dist.get(target));
            stats.put("verticesVisited", pathList.size());
            stats.put("edgesUsed", pathList.size() - 1);
            stats.put("supportsNegativeWeights", true);
            stats.put("visitedCount", discoveredOrder.size());
            stats.put("vertices", jgraph.vertexSet().size());
            stats.put("edges", jgraph.edgeSet().size());
            stats.put("startVertex", source);
            stats.put("traversalOrder", discoveredOrder);
            stats.put("stepsTruncated", steps.size() >= MAX_STEP_RECORDS);

            return AlgorithmResult.builder()
                    .algorithmName("Bellman-Ford")
                    .executionTimeMs(executionTime)
                    .path(pathList)
                    .totalWeight(dist.get(target))
                    .statistics(stats)
                    .steps(steps)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing Bellman-Ford", e);
            return buildErrorResult("Bellman-Ford", e.getMessage());
        }
    }

    private boolean anyEdgeRelaxable(org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph,
                                     Map<String, Double> dist) {
        for (DefaultWeightedEdge edge : jgraph.edgeSet()) {
            String u = jgraph.getEdgeSource(edge);
            String v = jgraph.getEdgeTarget(edge);
            if (dist.get(u) + jgraph.getEdgeWeight(edge) < dist.get(v)) {
                return true;
            }
            if (jgraph.getType().isUndirected()
                    && dist.get(v) + jgraph.getEdgeWeight(edge) < dist.get(u)) {
                return true;
            }
        }
        return false;
    }

    /* =========================
       A *
       ========================= */
    public AlgorithmResult aStar(Long graphId, String source, String target) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            if (!jgraph.containsVertex(source) || !jgraph.containsVertex(target)) {
                throw new IllegalArgumentException("Graph must contain the source and target vertices");
            }

            // ---- Build heuristic ----
            AStarAdmissibleHeuristic<String> heuristic =
                    buildMinEdgeTimesMinHopsHeuristic(jgraph, target);

            long startTime = System.currentTimeMillis();

            // ---- Manual A* (open set keyed by f = g + h) with step tracking ----
            PriorityQueue<AbstractMap.SimpleEntry<String, Double>> open = new PriorityQueue<>(
                    Comparator.comparingDouble(AbstractMap.SimpleEntry::getValue));
            LinkedHashSet<String> openSet = new LinkedHashSet<>();
            Map<String, Double> gScore = new HashMap<>();
            Map<String, Double> fScore = new HashMap<>();
            Map<String, String> parent = new HashMap<>();
            Set<String> closed = new HashSet<>();
            List<String> expandedOrder = new ArrayList<>();

            gScore.put(source, 0.0);
            fScore.put(source, heuristic.getCostEstimate(source, target));
            open.add(new AbstractMap.SimpleEntry<>(source, fScore.get(source)));
            openSet.add(source);

            List<AlgorithmStep> steps = new ArrayList<>();
            steps.add(AlgorithmStep.builder()
                    .type("START")
                    .nodeId(source)
                    .data(Map.of("stepNumber", 1))
                    .description("Bước 1: Bắt đầu từ " + source + " (khoảng cách 0)")
                    .build());

            boolean targetReached = false;
            while (!open.isEmpty()) {
                AbstractMap.SimpleEntry<String, Double> entry = open.poll();
                String v = entry.getKey();
                if (!fScore.get(v).equals(entry.getValue())) {
                    continue; // stale entry (better f-score found later)
                }
                openSet.remove(v);

                if (v.equals(target)) {
                    targetReached = true;
                    break;
                }

                closed.add(v);
                expandedOrder.add(v);

                // Frontier = open set (queue state at visit time)
                List<String> frontier = new ArrayList<>(openSet);

                if (!v.equals(source) && steps.size() < MAX_STEP_RECORDS) {
                    Map<String, Object> data = new HashMap<>();
                    data.put("stepNumber", steps.size() + 1);
                    data.put("frontier", frontier);
                    steps.add(AlgorithmStep.builder()
                            .type("VISIT")
                            .nodeId(v)
                            .fromNodeId(parent.get(v))
                            .toNodeId(v)
                            .weight(gScore.get(v))
                            .data(data)
                            .description("Bước " + (steps.size() + 1) + ": " + parent.get(v) + " → " + v)
                            .build());
                }

                // Relax outgoing edges
                double g = gScore.get(v);
                for (DefaultWeightedEdge e : jgraph.outgoingEdgesOf(v)) {
                    String u = Graphs.getOppositeVertex(jgraph, e, v);
                    double tentative = g + jgraph.getEdgeWeight(e);
                    if (closed.contains(u) && tentative >= gScore.getOrDefault(u, Double.POSITIVE_INFINITY)) {
                        continue;
                    }
                    if (!gScore.containsKey(u) || tentative < gScore.get(u)) {
                        gScore.put(u, tentative);
                        parent.put(u, v);
                        double f = tentative + heuristic.getCostEstimate(u, target);
                        fScore.put(u, f);
                        open.add(new AbstractMap.SimpleEntry<>(u, f));
                        openSet.add(u);
                    }
                }
            }

            if (!targetReached) {
                return buildErrorResult(
                        "A*",
                        "No path exists between " + source + " and " + target
                );
            }

            // Reconstruct path from parent map
            List<String> pathList = new ArrayList<>();
            for (String v = target; v != null; v = parent.get(v)) {
                pathList.add(v);
            }
            Collections.reverse(pathList);

            long executionTime = System.currentTimeMillis() - startTime;

            Map<String, Object> stats = new HashMap<>();
            stats.put("pathLength", pathList.size() - 1);
            stats.put("totalWeight", gScore.get(target));
            stats.put("verticesVisited", pathList.size());
            stats.put("edgesUsed", pathList.size() - 1);
            stats.put("heuristicUsed", "min-edge-weight × min-hops-to-goal");
            stats.put("admissible", true);
            stats.put("visitedCount", expandedOrder.size());
            stats.put("vertices", jgraph.vertexSet().size());
            stats.put("edges", jgraph.edgeSet().size());
            stats.put("startVertex", source);
            stats.put("traversalOrder", expandedOrder);
            stats.put("stepsTruncated", steps.size() >= MAX_STEP_RECORDS);

            return AlgorithmResult.builder()
                    .algorithmName("A*")
                    .executionTimeMs(executionTime)
                    .path(pathList)
                    .totalWeight(gScore.get(target))
                    .statistics(stats)
                    .steps(steps)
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