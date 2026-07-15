package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.Graph;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.alg.spanning.KruskalMinimumSpanningTree;
import org.jgrapht.alg.spanning.PrimMinimumSpanningTree;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MSTService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    /**
     * Find MST using Kruskal algorithm
     */
    public AlgorithmResult kruskal(Long graphId) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            if (jgraph.vertexSet().isEmpty()) {
                return buildErrorResult("Kruskal", "Graph is empty");
            }

            long startTime = System.currentTimeMillis();

            KruskalMinimumSpanningTree<String, DefaultWeightedEdge> algorithm =
                    new KruskalMinimumSpanningTree<>(jgraph);

            Set<DefaultWeightedEdge> mstEdges =
                    algorithm.getSpanningTree().getEdges();
            double totalWeight =
                    algorithm.getSpanningTree().getWeight();

            long executionTime = System.currentTimeMillis() - startTime;

            // Nếu không đủ |V|-1 cạnh → đồ thị không liên thông
            if (mstEdges.size() != jgraph.vertexSet().size() - 1) {
                return buildErrorResult(
                        "Kruskal",
                        "Graph is not connected, MST does not exist"
                );
            }

            List<String> edgeList = mstEdges.stream()
                    .map(edge -> String.format(
                            "%s-%s (%.2f)",
                            jgraph.getEdgeSource(edge),
                            jgraph.getEdgeTarget(edge),
                            jgraph.getEdgeWeight(edge)
                    ))
                    .collect(Collectors.toList());

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("vertices", jgraph.vertexSet().size());
            statistics.put("edgesInMST", mstEdges.size());
            statistics.put("originalEdges", jgraph.edgeSet().size());
            statistics.put("totalWeight", totalWeight);
            statistics.put("algorithmType", "Greedy");

            return AlgorithmResult.builder()
                    .algorithmName("Kruskal")
                    .executionTimeMs(executionTime)
                    .totalWeight(totalWeight)
                    .result(edgeList)
                    .statistics(statistics)
                    .success(true)
                    .build();

        } catch (Exception e) {
            log.error("Error executing Kruskal algorithm", e);
            return buildErrorResult("Kruskal", e.getMessage());
        }
    }

    /**
     * Find MST using Prim algorithm
     */
    public AlgorithmResult prim(Long graphId) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            if (jgraph.vertexSet().isEmpty()) {
                return buildErrorResult("Prim", "Graph is empty");
            }

            long startTime = System.currentTimeMillis();

            PrimMinimumSpanningTree<String, DefaultWeightedEdge> algorithm =
                    new PrimMinimumSpanningTree<>(jgraph);

            Set<DefaultWeightedEdge> mstEdges =
                    algorithm.getSpanningTree().getEdges();
            double totalWeight =
                    algorithm.getSpanningTree().getWeight();

            long executionTime = System.currentTimeMillis() - startTime;

            if (mstEdges.size() != jgraph.vertexSet().size() - 1) {
                return buildErrorResult(
                        "Prim",
                        "Graph is not connected, MST does not exist"
                );
            }

            List<String> edgeList = mstEdges.stream()
                    .map(edge -> String.format(
                            "%s-%s (%.2f)",
                            jgraph.getEdgeSource(edge),
                            jgraph.getEdgeTarget(edge),
                            jgraph.getEdgeWeight(edge)
                    ))
                    .collect(Collectors.toList());

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("vertices", jgraph.vertexSet().size());
            statistics.put("edgesInMST", mstEdges.size());
            statistics.put("originalEdges", jgraph.edgeSet().size());
            statistics.put("totalWeight", totalWeight);
            statistics.put("algorithmType", "Greedy");

            return AlgorithmResult.builder()
                    .algorithmName("Prim")
                    .executionTimeMs(executionTime)
                    .totalWeight(totalWeight)
                    .result(edgeList)
                    .statistics(statistics)
                    .success(true)
                    .build();

        } catch (Exception e) {
            log.error("Error executing Prim algorithm", e);
            return buildErrorResult("Prim", e.getMessage());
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

    private Graph getGraph(Long graphId) {
        return graphRepository.findById(graphId)
                .orElseThrow(() -> new RuntimeException("Graph not found with id: " + graphId));
    }

    private AlgorithmResult buildErrorResult(String algorithmName, String errorMessage) {
        return AlgorithmResult.builder()
                .algorithmName(algorithmName)
                .executionTimeMs(0L)
                .success(false)
                .errorMessage(errorMessage)
                .build();
    }
}