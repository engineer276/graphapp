package com.graphapp.controller;

import com.graphapp.dto.*;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.model.InputParameter;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.service.algorithm.*;
import com.graphapp.service.execution.AlgorithmExecutionDispatcher;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/user/algorithms")
@RequiredArgsConstructor
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@PreAuthorize("hasRole('USER')")
@Tag(name = "Graph Algorithms", description = "APIs for executing graph algorithms")
public class AlgorithmController {

    private final ShortestPathService shortestPathService;
    private final MSTService mstService;
    private final MaxCliqueService maxCliqueService;
    private final PageRankService pageRankService;
    private final GraphColoringService graphColoringService;
    private final LouvainCommunityService louvainCommunityService;
    private final AlgorithmExecutionDispatcher algorithmExecutionDispatcher;
    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;

    // ============== Shortest Path Algorithms ==============

    @PostMapping("/shortest-path/dijkstra")
    @Operation(summary = "Dijkstra's Algorithm", description = "Find shortest path using Dijkstra algorithm")
    public ResponseEntity<AlgorithmResult> dijkstra(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = shortestPathService.dijkstra(
                request.getGraphId(),
                request.getSourceVertex(),
                request.getTargetVertex()
        );
        return ResponseEntity.ok(result);
    }

    @PostMapping("/shortest-path/bellman-ford")
    @Operation(summary = "Bellman-Ford Algorithm", description = "Find shortest path using Bellman-Ford algorithm")
    public ResponseEntity<AlgorithmResult> bellmanFord(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = shortestPathService.bellmanFord(
                request.getGraphId(),
                request.getSourceVertex(),
                request.getTargetVertex()
        );
        return ResponseEntity.ok(result);
    }

    @PostMapping("/shortest-path/astar")
    @Operation(summary = "A* Algorithm", description = "Find shortest path using A* algorithm")
    public ResponseEntity<AlgorithmResult> aStar(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = shortestPathService.aStar(
                request.getGraphId(),
                request.getSourceVertex(),
                request.getTargetVertex()
        );
        return ResponseEntity.ok(result);
    }

    @PostMapping("/shortest-path/compare")
    @Operation(summary = "Compare Shortest Path Algorithms", description = "Run all shortest path algorithms and compare results")
    public ResponseEntity<ComparisonResult> compareShortestPath(@Valid @RequestBody AlgorithmRequest request) {
        List<AlgorithmResult> results = shortestPathService.compareAll(
                request.getGraphId(),
                request.getSourceVertex(),
                request.getTargetVertex()
        );

        ComparisonResult comparison = buildComparison(results, "Shortest Path");
        return ResponseEntity.ok(comparison);
    }

    // ============== MST Algorithms ==============

    @PostMapping("/mst/kruskal")
    @Operation(summary = "Kruskal's Algorithm", description = "Find MST using Kruskal algorithm")
    public ResponseEntity<AlgorithmResult> kruskal(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = mstService.kruskal(request.getGraphId());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/mst/prim")
    @Operation(summary = "Prim's Algorithm", description = "Find MST using Prim algorithm")
    public ResponseEntity<AlgorithmResult> prim(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = mstService.prim(request.getGraphId());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/mst/compare")
    @Operation(summary = "Compare MST Algorithms", description = "Run all MST algorithms and compare results")
    public ResponseEntity<ComparisonResult> compareMST(@Valid @RequestBody AlgorithmRequest request) {
        List<AlgorithmResult> results = mstService.compareAll(request.getGraphId());
        ComparisonResult comparison = buildComparison(results, "Minimum Spanning Tree");
        return ResponseEntity.ok(comparison);
    }

    // ============== Max Clique Algorithms ==============

    @PostMapping("/clique/max")
    @Operation(summary = "Find Maximum Clique", description = "Find the maximum clique using Bron-Kerbosch algorithm")
    public ResponseEntity<AlgorithmResult> maxClique(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = maxCliqueService.findMaxClique(request.getGraphId());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/clique/all-maximal")
    @Operation(summary = "Find All Maximal Cliques", description = "Find all maximal cliques in the graph")
    public ResponseEntity<AlgorithmResult> allMaximalCliques(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = maxCliqueService.findAllMaximalCliques(request.getGraphId());
        return ResponseEntity.ok(result);
    }

    // ============== PageRank Algorithm ==============

    @PostMapping("/pagerank")
    @Operation(summary = "Calculate PageRank", description = "Calculate PageRank scores for all vertices")
    public ResponseEntity<AlgorithmResult> pageRank(@Valid @RequestBody AlgorithmRequest request) {
        Double dampingFactor = request.getParameters() != null ?
                (Double) request.getParameters().get("dampingFactor") : null;
        Integer maxIterations = request.getParameters() != null ?
                (Integer) request.getParameters().get("maxIterations") : null;

        AlgorithmResult result = pageRankService.calculatePageRank(
                request.getGraphId(),
                dampingFactor,
                maxIterations
        );
        return ResponseEntity.ok(result);
    }

    @PostMapping("/pagerank/top")
    @Operation(summary = "Find Most Important Vertices", description = "Find top N vertices by PageRank score")
    public ResponseEntity<AlgorithmResult> topImportantVertices(@Valid @RequestBody AlgorithmRequest request) {
        Integer topN = request.getParameters() != null ?
                (Integer) request.getParameters().get("topN") : 10;

        AlgorithmResult result = pageRankService.findMostImportantVertices(
                request.getGraphId(),
                topN
        );
        return ResponseEntity.ok(result);
    }

    // ============== Graph Coloring & Community Detection ==============

    @PostMapping("/graph-coloring")
    @Operation(summary = "Bounded-Degree Graph Coloring", description = "Color graph vertices using greedy bounded-degree coloring")
    public ResponseEntity<AlgorithmResult> color(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = graphColoringService.color(request.getGraphId());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/louvain-community")
    @Operation(summary = "Louvain Community Detection", description = "Detect communities using simplified Louvain modularity")
    public ResponseEntity<AlgorithmResult> louvain(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = louvainCommunityService.detect(request.getGraphId());
        return ResponseEntity.ok(result);
    }

    // ============== Available Algorithms ==============

    @GetMapping("/available")
    @Operation(summary = "List available algorithms", description = "Get all APPROVED algorithms with complexity info")
    public ResponseEntity<List<Map<String, Object>>> getAvailableAlgorithms() {
        List<AlgorithmDefinition> algorithms = algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED);
        List<Map<String, Object>> result = algorithms.stream().map(def -> {
            Map<String, Object> item = new HashMap<>();
            String slug = def.getBuiltinServiceName() != null
                    ? def.getBuiltinServiceName()
                    : def.getName().toLowerCase().replaceAll("\\s+", "-");
            item.put("slug", slug);
            item.put("name", def.getName());
            item.put("category", def.getCategory());
            item.put("timeComplexity", def.getTimeComplexity());
            item.put("spaceComplexity", def.getSpaceComplexity());
            item.put("source", def.getSource() != null ? def.getSource().name() : "BUILTIN");

            boolean needsSource = false;
            boolean needsTarget = false;
            if (def.getInputParameters() != null) {
                for (InputParameter p : def.getInputParameters()) {
                    if ("sourceVertex".equals(p.getName()) || "source".equals(p.getName())) {
                        needsSource = true;
                    }
                    if ("targetVertex".equals(p.getName()) || "target".equals(p.getName())) {
                        needsTarget = true;
                    }
                }
            }
            item.put("needsSourceVertex", needsSource);
            item.put("needsTargetVertex", needsTarget);
            return item;
        }).toList();
        return ResponseEntity.ok(result);
    }

    // ============== Helper Methods ==============

    private ComparisonResult buildComparison(List<AlgorithmResult> results, String category) {
        Map<String, Object> summary = new HashMap<>();

        // Find fastest algorithm
        AlgorithmResult fastest = results.stream()
                .filter(AlgorithmResult::isSuccess)
                .min(Comparator.comparing(AlgorithmResult::getExecutionTimeMs))
                .orElse(null);

        // Calculate average execution time
        double avgTime = results.stream()
                .filter(AlgorithmResult::isSuccess)
                .mapToLong(AlgorithmResult::getExecutionTimeMs)
                .average()
                .orElse(0.0);

        summary.put("category", category);
        summary.put("totalAlgorithms", results.size());
        summary.put("successfulRuns", results.stream().filter(AlgorithmResult::isSuccess).count());
        summary.put("fastestAlgorithm", fastest != null ? fastest.getAlgorithmName() : "N/A");
        summary.put("fastestTime", fastest != null ? fastest.getExecutionTimeMs() : 0);
        summary.put("averageExecutionTime", avgTime);

        String recommendation = fastest != null ?
                String.format("For this graph, %s performed best with %d ms execution time",
                        fastest.getAlgorithmName(), fastest.getExecutionTimeMs()) :
                "No successful algorithm execution";

        return ComparisonResult.builder()
                .results(results)
                .summary(summary)
                .recommendation(recommendation)
                .build();
    }

    @PostMapping("/execute")
    @Operation(summary = "Execute an algorithm", description = "Run any algorithm (builtin or contributed) on a graph, with step-by-step results")
    public ResponseEntity<AlgorithmResult> executeAlgorithm(@Valid @RequestBody AlgorithmExecuteRequest request) {
        AlgorithmResult result = algorithmExecutionDispatcher.execute(request);
        return ResponseEntity.ok(result);
    }
}