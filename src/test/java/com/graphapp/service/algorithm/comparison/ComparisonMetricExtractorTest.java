package com.graphapp.service.algorithm.comparison;

import com.graphapp.dto.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ComparisonMetricExtractorTest {

    private final ComparisonMetricExtractor extractor = new ComparisonMetricExtractor();

    @Test
    void cliqueExtractsStepCountFromResultListAndQualityFromStatistics() {
        AlgorithmResult r = AlgorithmResult.builder()
                .algorithmName("Max Clique")
                .success(true)
                .statistics(Map.of("maxCliqueSize", 3))
                .result(List.of("A", "B", "C"))
                .executionTimeMs(15L)
                .build();
        ComparisonCandidate c = ComparisonCandidate.builder()
                .slug("max-clique").name("Max Clique").source("BUILTIN")
                .category("CLIQUE").timeComplexity("O(2^V)").spaceComplexity("O(2^V)")
                .supportedGraphTypes(List.of("UNDIRECTED"))
                .build();
        ComparisonEntry entry = extractor.toEntry(r, c);
        assertEquals(3, entry.getStepCount());
        assertEquals(3.0, entry.getQualityMetric());
        assertEquals("SUCCESS", entry.getStatus());
        assertEquals("CLIQUE", entry.getCategory());
    }

    @Test
    void constraintProgrammingExtractsStepsFromResultMap() {
        AlgorithmResult r = AlgorithmResult.builder()
                .algorithmName("CP Solver")
                .success(true)
                .result(Map.of("solved", true, "steps", List.of(1, 2, 3)))
                .executionTimeMs(20L)
                .build();
        ComparisonCandidate c = ComparisonCandidate.builder()
                .slug("cp-solver").name("CP Solver").source("BUILTIN")
                .category("CONSTRAINT_PROGRAMMING").timeComplexity("O(d^n)").spaceComplexity("O(n)")
                .supportedGraphTypes(List.of("UNDIRECTED"))
                .build();
        ComparisonEntry entry = extractor.toEntry(r, c);
        assertEquals(3, entry.getStepCount());
        assertEquals(1.0, entry.getQualityMetric());
        assertEquals("SUCCESS", entry.getStatus());
    }

    @Test
    void constrainedClusteringQualityFromStatisticsClusterCount() {
        AlgorithmResult r = AlgorithmResult.builder()
                .algorithmName("CC++ Constrained Clustering")
                .success(true)
                .statistics(Map.of("clusterCount", 2))
                .result(List.of("cluster1", "cluster2"))
                .executionTimeMs(10L)
                .build();
        ComparisonCandidate c = ComparisonCandidate.builder()
                .slug("cc++").name("CC++ Constrained Clustering").source("BUILTIN")
                .category("CONSTRAINED_CLUSTERING").timeComplexity("O(V+E)").spaceComplexity("O(V)")
                .supportedGraphTypes(List.of("UNDIRECTED"))
                .build();
        ComparisonEntry entry = extractor.toEntry(r, c);
        assertEquals(2.0, entry.getQualityMetric());
        assertEquals("SUCCESS", entry.getStatus());
    }

    @Test
    void shortestPathExtractsTotalWeightAndStepsFromStepsList() {
        AlgorithmResult r = AlgorithmResult.builder()
                .algorithmName("Dijkstra")
                .success(true)
                .totalWeight(42.0)
                .steps(List.of(
                    AlgorithmStep.builder().fromNodeId("A").toNodeId("B").build(),
                    AlgorithmStep.builder().fromNodeId("B").toNodeId("C").build()))
                .executionTimeMs(5L)
                .build();
        ComparisonCandidate c = ComparisonCandidate.builder()
                .slug("dijkstra").name("Dijkstra Shortest Path").source("BUILTIN")
                .category("SHORTEST_PATH").timeComplexity("O((V+E) log V)").spaceComplexity("O(V)")
                .supportedGraphTypes(List.of("UNDIRECTED", "DIRECTED"))
                .build();
        ComparisonEntry entry = extractor.toEntry(r, c);
        assertEquals(42.0, entry.getQualityMetric());
        assertEquals(2, entry.getStepCount());
        assertEquals("SUCCESS", entry.getStatus());
    }

    @Test
    void graphColoringExtractsColorCount() {
        AlgorithmResult r = AlgorithmResult.builder()
                .algorithmName("Graph Coloring")
                .success(true)
                .statistics(Map.of("colorCount", 3))
                .executionTimeMs(8L)
                .build();
        ComparisonCandidate c = ComparisonCandidate.builder()
                .slug("graph-coloring").name("Graph Coloring").source("BUILTIN")
                .category("GRAPH_COLORING").timeComplexity("O(V²+VE)").spaceComplexity("O(V)")
                .supportedGraphTypes(List.of("UNDIRECTED"))
                .build();
        ComparisonEntry entry = extractor.toEntry(r, c);
        assertEquals(3.0, entry.getQualityMetric());
        assertEquals("SUCCESS", entry.getStatus());
    }

    @Test
    void failedWithTimeoutDetected() {
        AlgorithmResult r = AlgorithmResult.builder()
                .algorithmName("Dijkstra")
                .success(false)
                .errorMessage("execution timed out after 60 seconds")
                .executionTimeMs(60000L)
                .build();
        ComparisonCandidate c = ComparisonCandidate.builder()
                .slug("dijkstra").name("Dijkstra").source("BUILTIN")
                .category("SHORTEST_PATH").timeComplexity("O((V+E) log V)").spaceComplexity("O(V)")
                .supportedGraphTypes(List.of("UNDIRECTED", "DIRECTED"))
                .build();
        ComparisonEntry entry = extractor.toEntry(r, c);
        assertEquals("TIMEOUT", entry.getStatus());
    }
}