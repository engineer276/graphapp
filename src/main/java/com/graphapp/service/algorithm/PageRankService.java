package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.Graph;
import org.jgrapht.alg.scoring.PageRank;
import org.jgrapht.graph.DefaultEdge;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PageRankService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    /**
     * Calculate PageRank scores for all vertices
     */
    public AlgorithmResult calculatePageRank(Long graphId, Double dampingFactor, Integer maxIterations) {
        try {
            com.graphapp.model.Graph graph = getGraph(graphId);
            Graph<String, DefaultEdge> jgraph = converter.toSimpleGraph(graph);

            // Default parameters
            double damping = dampingFactor != null ? dampingFactor : 0.85;
            int iterations = maxIterations != null ? maxIterations : 100;

            long startTime = System.currentTimeMillis();

            Map<String, Double> scores = calculatePageRankOnGraph(jgraph, damping, iterations);

            long executionTime = System.currentTimeMillis() - startTime;

            // Sort vertices by PageRank score
            List<Map.Entry<String, Double>> sortedScores = scores.entrySet().stream()
                    .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                    .toList(); // FIX: collect to list first

            // FIX: Build result with proper rank calculation
            List<Map<String, Object>> rankedVertices = new ArrayList<>();
            int rank = 1;
            for (Map.Entry<String, Double> entry : sortedScores) {
                Map<String, Object> vertexInfo = new HashMap<>();
                vertexInfo.put("vertex", entry.getKey());
                vertexInfo.put("score", entry.getValue());
                vertexInfo.put("rank", rank++);
                rankedVertices.add(vertexInfo);
            }

            // Calculate statistics
            double highestScore = sortedScores.isEmpty() ? 0 : sortedScores.get(0).getValue();
            double lowestScore = sortedScores.isEmpty() ? 0 : sortedScores.get(sortedScores.size() - 1).getValue();
            double averageScore = scores.values().stream()
                    .mapToDouble(Double::doubleValue)
                    .average()
                    .orElse(0.0);

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("dampingFactor", damping);
            statistics.put("maxIterations", iterations);
            statistics.put("vertexCount", scores.size());
            statistics.put("highestScore", highestScore);
            statistics.put("lowestScore", lowestScore);
            statistics.put("averageScore", averageScore);

            // Top 10 vertices
            List<Map<String, Object>> top10 = rankedVertices.stream()
                    .limit(10)
                    .collect(Collectors.toList());
            statistics.put("top10Vertices", top10);

            return AlgorithmResult.builder()
                    .algorithmName("PageRank")
                    .executionTimeMs(executionTime)
                    .result(rankedVertices)
                    .statistics(statistics)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error calculating PageRank", e);
            return buildErrorResult("PageRank", e.getMessage());
        }
    }

    /**
     * Calculate PageRank scores on a JGraphT graph (testable, no Spring deps)
     */
    Map<String, Double> calculatePageRankOnGraph(Graph<String, DefaultEdge> graph, double dampingFactor, int maxIterations) {
        PageRank<String, DefaultEdge> pageRank = new PageRank<>(graph, dampingFactor, maxIterations);
        return pageRank.getScores();
    }

    /**
     * Find most important vertices (top N by PageRank)
     */
    public AlgorithmResult findMostImportantVertices(Long graphId, Integer topN) {
        try {
            AlgorithmResult fullResult = calculatePageRank(graphId, null, null);

            if (!fullResult.isSuccess()) {
                return fullResult;
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> allVertices = (List<Map<String, Object>>) fullResult.getResult();

            int n = topN != null ? topN : 10;
            List<Map<String, Object>> topVertices = allVertices.stream()
                    .limit(n)
                    .collect(Collectors.toList());

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("topN", n);
            statistics.put("totalVertices", allVertices.size());
            statistics.put("topVertices", topVertices);

            return AlgorithmResult.builder()
                    .algorithmName("Top Important Vertices")
                    .executionTimeMs(fullResult.getExecutionTimeMs())
                    .result(topVertices)
                    .statistics(statistics)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error finding most important vertices", e);
            return buildErrorResult("Top Important Vertices", e.getMessage());
        }
    }

    private com.graphapp.model.Graph getGraph(Long graphId) {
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