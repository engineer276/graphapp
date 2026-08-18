package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.AlgorithmStep;
import com.graphapp.model.Graph;
import com.graphapp.model.GraphType;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.Graphs;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MSTService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    public AlgorithmResult kruskal(Long graphId) {
        try {
            Graph graph = getGraph(graphId);

            if (graph.getType() == GraphType.DIRECTED) {
                return buildErrorResult("Kruskal",
                        "Minimum Spanning Tree requires an undirected graph. " +
                        "Please create or use an undirected graph.");
            }

            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            if (jgraph.vertexSet().isEmpty()) {
                return buildErrorResult("Kruskal", "Graph is empty");
            }

            long startTime = System.currentTimeMillis();

            // ---- Manual Kruskal with per-edge playback steps ----
            List<DefaultWeightedEdge> sortedEdges = new ArrayList<>(jgraph.edgeSet());
            sortedEdges.sort(Comparator.comparingDouble(jgraph::getEdgeWeight));

            Map<String, String> parent = new HashMap<>();
            for (String v : jgraph.vertexSet()) {
                parent.put(v, v);
            }

            List<String> edgeList = new ArrayList<>();
            List<AlgorithmStep> steps = new ArrayList<>();
            double totalWeight = 0;
            int mstEdgeCount = 0;

            for (DefaultWeightedEdge edge : sortedEdges) {
                String u = jgraph.getEdgeSource(edge);
                String v = jgraph.getEdgeTarget(edge);
                if (!mstUnion(parent, u, v)) continue; // cycle — skip
                double w = jgraph.getEdgeWeight(edge);
                totalWeight += w;
                mstEdgeCount++;
                edgeList.add(String.format("%s-%s (%.2f)", u, v, w));
                steps.add(AlgorithmStep.builder()
                        .type("ADD_EDGE")
                        .fromNodeId(u)
                        .toNodeId(v)
                        .weight(w)
                        .data(Map.of("stepNumber", steps.size() + 1, "weight", w))
                        .description("Bước " + (steps.size() + 1) + ": Thêm cạnh " + u + " - " + v + " (" + String.format("%.2f", w) + ") vào cây khung")
                        .build());
            }

            long executionTime = System.currentTimeMillis() - startTime;

            // Nếu không đủ |V|-1 cạnh → đồ thị không liên thông
            if (mstEdgeCount != jgraph.vertexSet().size() - 1) {
                return buildErrorResult(
                        "Kruskal",
                        "Graph is not connected, MST does not exist"
                );
            }

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("vertices", jgraph.vertexSet().size());
            statistics.put("edgesInMST", mstEdgeCount);
            statistics.put("originalEdges", jgraph.edgeSet().size());
            statistics.put("totalWeight", totalWeight);
            statistics.put("algorithmType", "Greedy");

            return AlgorithmResult.builder()
                    .algorithmName("Kruskal")
                    .executionTimeMs(executionTime)
                    .result(edgeList)
                    .totalWeight(totalWeight)
                    .statistics(statistics)
                    .steps(steps)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing Kruskal algorithm for graph {}", graphId, e);
            String message = e.getMessage();
            if (message == null || message.isBlank()) {
                message = "Internal error: " + e.getClass().getSimpleName();
            }
            return buildErrorResult("Kruskal", message);
        }
    }

    public AlgorithmResult prim(Long graphId) {
        try {
            Graph graph = getGraph(graphId);

            if (graph.getType() == GraphType.DIRECTED) {
                return buildErrorResult("Prim",
                        "Minimum Spanning Tree requires an undirected graph. " +
                        "Please create or use an undirected graph.");
            }

            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            if (jgraph.vertexSet().isEmpty()) {
                return buildErrorResult("Prim", "Graph is empty");
            }

            long startTime = System.currentTimeMillis();

            // ---- Manual Prim with per-edge playback steps ----
            Set<String> inTree = new HashSet<>();
            String start = jgraph.vertexSet().iterator().next();
            inTree.add(start);

            // ponytail: plain PQ; stale entries (both endpoints already in tree) skipped on poll
            PriorityQueue<AbstractMap.SimpleEntry<DefaultWeightedEdge, Double>> pq =
                    new PriorityQueue<>(Comparator.comparingDouble(Map.Entry::getValue));
            for (DefaultWeightedEdge e : jgraph.edgesOf(start)) {
                pq.add(new AbstractMap.SimpleEntry<>(e, jgraph.getEdgeWeight(e)));
            }

            List<String> edgeList = new ArrayList<>();
            List<AlgorithmStep> steps = new ArrayList<>();
            double totalWeight = 0;
            int mstEdgeCount = 0;

            while (!pq.isEmpty() && mstEdgeCount < jgraph.vertexSet().size() - 1) {
                Map.Entry<DefaultWeightedEdge, Double> entry = pq.poll();
                DefaultWeightedEdge edge = entry.getKey();
                String u = jgraph.getEdgeSource(edge);
                String v = jgraph.getEdgeTarget(edge);
                if (inTree.contains(u) && inTree.contains(v)) continue; // stale
                String added = inTree.contains(u) ? v : u;
                inTree.add(added);
                double w = entry.getValue();
                totalWeight += w;
                mstEdgeCount++;
                edgeList.add(String.format("%s-%s (%.2f)", u, v, w));
                steps.add(AlgorithmStep.builder()
                        .type("ADD_EDGE")
                        .fromNodeId(u)
                        .toNodeId(v)
                        .weight(w)
                        .data(Map.of("stepNumber", steps.size() + 1, "weight", w))
                        .description("Bước " + (steps.size() + 1) + ": Thêm cạnh " + u + " - " + v + " (" + String.format("%.2f", w) + ") vào cây khung")
                        .build());
                for (DefaultWeightedEdge ne : jgraph.edgesOf(added)) {
                    String other = Graphs.getOppositeVertex(jgraph, ne, added);
                    if (!inTree.contains(other)) {
                        pq.add(new AbstractMap.SimpleEntry<>(ne, jgraph.getEdgeWeight(ne)));
                    }
                }
            }

            long executionTime = System.currentTimeMillis() - startTime;

            if (mstEdgeCount != jgraph.vertexSet().size() - 1) {
                return buildErrorResult(
                        "Prim",
                        "Graph is not connected, MST does not exist"
                );
            }

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("vertices", jgraph.vertexSet().size());
            statistics.put("edgesInMST", mstEdgeCount);
            statistics.put("originalEdges", jgraph.edgeSet().size());
            statistics.put("totalWeight", totalWeight);
            statistics.put("algorithmType", "Greedy");

            return AlgorithmResult.builder()
                    .algorithmName("Prim")
                    .executionTimeMs(executionTime)
                    .result(edgeList)
                    .totalWeight(totalWeight)
                    .statistics(statistics)
                    .steps(steps)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing Prim algorithm for graph {}", graphId, e);
            String message = e.getMessage();
            if (message == null || message.isBlank()) {
                message = "Internal error: " + e.getClass().getSimpleName();
            }
            return buildErrorResult("Prim", message);
        }
    }

    /**
     * Compare both MST algorithms
     */
    public List<AlgorithmResult> compareAll(Long graphId) {
        List<AlgorithmResult> results = new ArrayList<>();

        results.add(kruskal(graphId));
        results.add(prim(graphId));

        return results;
    }

/* =======================
       Union-Find helpers (manual Kruskal)
    ======================= */
    private String mstFind(Map<String, String> parent, String v) {
        String root = v;
        while (!root.equals(parent.get(root))) {
            root = parent.get(root);
        }
        // path compression
        String cur = v;
        while (!cur.equals(root)) {
            String next = parent.get(cur);
            parent.put(cur, root);
            cur = next;
        }
        return root;
    }

    private boolean mstUnion(Map<String, String> parent, String a, String b) {
        String ra = mstFind(parent, a);
        String rb = mstFind(parent, b);
        if (ra.equals(rb)) return false;
        parent.put(ra, rb);
        return true;
    }

    private Graph getGraph(Long graphId) {
        return graphRepository.findById(graphId)
                .orElseThrow(() -> new RuntimeException("Graph not found with id: " + graphId));
    }

    private AlgorithmResult buildErrorResult(String algorithmName, String errorMessage) {
        return AlgorithmResult.builder()
                .algorithmName(algorithmName)
                .success(false)
                .errorMessage(errorMessage)
                .source("BUILTIN")
                .build();
    }
}