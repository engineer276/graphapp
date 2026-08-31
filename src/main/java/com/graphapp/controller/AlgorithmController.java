package com.graphapp.controller;

import com.graphapp.dto.*;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.model.InputParameter;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.service.BuiltinAlgorithmRegistry;
import com.graphapp.service.algorithm.*;
import com.graphapp.service.algorithm.comparison.AlgorithmComparisonService;
import com.graphapp.service.execution.AlgorithmExecutionDispatcher;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/user/algorithms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
@Tag(name = "Graph Algorithms", description = "APIs for executing graph algorithms")
public class AlgorithmController {

    private final ShortestPathService shortestPathService;
    private final MSTService mstService;
    private final MaxCliqueService maxCliqueService;
    private final PageRankService pageRankService;
    private final GraphColoringService graphColoringService;
    private final LabelPropagationCommunityService labelPropagationCommunityService;
    private final TraversalService traversalService;
    private final ConstrainedClusteringService constrainedClusteringService;
    private final AlgorithmExecutionDispatcher algorithmExecutionDispatcher;
    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;
    private final BuiltinAlgorithmRegistry builtinAlgorithmRegistry;
    private final AlgorithmComparisonService comparisonService;

    private static final Logger log = LoggerFactory.getLogger(AlgorithmController.class);

    // ============== Shortest Path Algorithms ==============

    @PostMapping("/shortest-path/dijkstra")
    @Operation(summary = "Dijkstra's Algorithm", description = "Find shortest path using Dijkstra algorithm")
    public ResponseEntity<AlgorithmResult> dijkstra(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = shortestPathService.dijkstra(
                request.getGraphId(),
                request.getSourceVertex(),
                request.getTargetVertex()
        );
        return ResponseEntity.ok(withVisualizationType(result, "dijkstra"));
    }

    @PostMapping("/shortest-path/bellman-ford")
    @Operation(summary = "Bellman-Ford Algorithm", description = "Find shortest path using Bellman-Ford algorithm")
    public ResponseEntity<AlgorithmResult> bellmanFord(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = shortestPathService.bellmanFord(
                request.getGraphId(),
                request.getSourceVertex(),
                request.getTargetVertex()
        );
        return ResponseEntity.ok(withVisualizationType(result, "bellman-ford"));
    }

    @PostMapping("/shortest-path/astar")
    @Operation(summary = "A* Algorithm", description = "Find shortest path using A* algorithm")
    public ResponseEntity<AlgorithmResult> aStar(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = shortestPathService.aStar(
                request.getGraphId(),
                request.getSourceVertex(),
                request.getTargetVertex()
        );
        return ResponseEntity.ok(withVisualizationType(result, "astar"));
    }

    @PostMapping("/shortest-path/compare")
    @Operation(summary = "Compare Shortest Path Algorithms", description = "Run all shortest path algorithms and compare results")
    public ResponseEntity<ComparisonResult> compareShortestPath(@Valid @RequestBody AlgorithmRequest request) {
        ComparisonRequest req = ComparisonRequest.builder()
                .graphId(request.getGraphId())
                .category("SHORTEST_PATH")
                .slugs(builtinSlugs("SHORTEST_PATH"))
                .sourceVertex(request.getSourceVertex())
                .targetVertex(request.getTargetVertex())
                .build();
        return ResponseEntity.ok(comparisonService.compare(req));
    }

    // ============== MST Algorithms ==============

    @PostMapping("/mst/kruskal")
    @Operation(summary = "Kruskal's Algorithm", description = "Find MST using Kruskal algorithm")
    public ResponseEntity<AlgorithmResult> kruskal(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = mstService.kruskal(request.getGraphId());
        return ResponseEntity.ok(withVisualizationType(result, "kruskal"));
    }

    @PostMapping("/mst/prim")
    @Operation(summary = "Prim's Algorithm", description = "Find MST using Prim algorithm")
    public ResponseEntity<AlgorithmResult> prim(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = mstService.prim(request.getGraphId());
        return ResponseEntity.ok(withVisualizationType(result, "prim"));
    }

    @PostMapping("/mst/compare")
    @Operation(summary = "Compare MST Algorithms", description = "Run all MST algorithms and compare results")
    public ResponseEntity<ComparisonResult> compareMST(@Valid @RequestBody AlgorithmRequest request) {
        ComparisonRequest req = ComparisonRequest.builder()
                .graphId(request.getGraphId())
                .category("MINIMUM_SPANNING_TREE")
                .slugs(builtinSlugs("MINIMUM_SPANNING_TREE"))
                .build();
        return ResponseEntity.ok(comparisonService.compare(req));
    }

    @PostMapping("/compare")
    @PreAuthorize("hasAnyRole('USER', 'CONTRIBUTOR')")
    @Operation(summary = "Compare algorithms in one category", description = "Run >=2 algorithms of the same category on one graph and compare performance")
    public ResponseEntity<ComparisonResult> compareAlgorithms(@Valid @RequestBody ComparisonRequest req) {
        return ResponseEntity.ok(comparisonService.compare(req));
    }

    // ============== Max Clique Algorithms ==============

    @PostMapping("/clique/max")
    @Operation(summary = "Find Maximum Clique", description = "Find the maximum clique using Bron-Kerbosch algorithm")
    public ResponseEntity<AlgorithmResult> maxClique(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = maxCliqueService.findMaxClique(request.getGraphId());
        return ResponseEntity.ok(withVisualizationType(result, "maxclique"));
    }

    @PostMapping("/clique/all-maximal")
    @Operation(summary = "Find All Maximal Cliques", description = "Find all maximal cliques in the graph")
    public ResponseEntity<AlgorithmResult> allMaximalCliques(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = maxCliqueService.findAllMaximalCliques(request.getGraphId());
        return ResponseEntity.ok(withVisualizationType(result, "maxclique"));
    }

    // ============== PageRank Algorithm ==============

    @PostMapping("/pagerank")
    @Operation(summary = "Calculate PageRank", description = "Calculate PageRank scores for all vertices")
    public ResponseEntity<AlgorithmResult> pageRank(@Valid @RequestBody AlgorithmRequest request) {
        Double dampingFactor = request.getParameters() != null
                && request.getParameters().get("dampingFactor") instanceof Number n ? n.doubleValue() : null;
        Integer maxIterations = request.getParameters() != null
                && request.getParameters().get("maxIterations") instanceof Number n ? n.intValue() : null;

        AlgorithmResult result = pageRankService.calculatePageRank(
                request.getGraphId(),
                dampingFactor,
                maxIterations
        );
        return ResponseEntity.ok(withVisualizationType(result, "pagerank"));
    }

    @PostMapping("/pagerank/top")
    @Operation(summary = "Find Most Important Vertices", description = "Find top N vertices by PageRank score")
    public ResponseEntity<AlgorithmResult> topImportantVertices(@Valid @RequestBody AlgorithmRequest request) {
        Integer topN = request.getParameters() != null
                && request.getParameters().get("topN") instanceof Number n ? n.intValue() : 10;

        AlgorithmResult result = pageRankService.findMostImportantVertices(
                request.getGraphId(),
                topN
        );
        return ResponseEntity.ok(withVisualizationType(result, "pagerank"));
    }

    // ============== Graph Coloring & Community Detection ==============

    @PostMapping("/graph-coloring")
    @Operation(summary = "Graph Coloring", description = "Color graph vertices. Pass parameter m to run M-coloring (backtracking); omit m for greedy coloring + chromatic number")
    public ResponseEntity<AlgorithmResult> color(@Valid @RequestBody AlgorithmRequest request) {
        Integer m = null;
        if (request.getParameters() != null && request.getParameters().get("m") instanceof Number n) {
            m = n.intValue();
        }
        AlgorithmResult result = graphColoringService.color(request.getGraphId(), m);
        return ResponseEntity.ok(withVisualizationType(result, "graphcoloring"));
    }

    @PostMapping("/louvain-community")
    @Operation(summary = "Label Propagation Community Detection", description = "Detect communities using label propagation")
    public ResponseEntity<AlgorithmResult> louvain(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = labelPropagationCommunityService.detect(request.getGraphId());
        return ResponseEntity.ok(withVisualizationType(result, "louvain"));
    }

    @PostMapping("/constrained-clustering")
    @Operation(summary = "CC++ Constrained Clustering", description = "Cluster vertices using Union-Find with MUST-LINK (graph edges) and CANNOT-LINK constraints")
    public ResponseEntity<AlgorithmResult> constrainedClustering(@Valid @RequestBody AlgorithmRequest request) {
        Long cannotLinkGraphId = null;
        if (request.getParameters() != null && request.getParameters().get("cannotLinkGraphId") instanceof Number n) {
            cannotLinkGraphId = n.longValue();
        }
        AlgorithmResult result = constrainedClusteringService.cluster(request.getGraphId(), cannotLinkGraphId);
        return ResponseEntity.ok(result);
    }

    // ============== Traversal Algorithms ==============

    @PostMapping("/traversal/bfs")
    @Operation(summary = "Breadth-First Search", description = "Traverse the graph using BFS starting from the first vertex")
    public ResponseEntity<AlgorithmResult> bfs(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = traversalService.bfs(
                request.getGraphId(),
                request.getSourceVertex()
        );
        return ResponseEntity.ok(withVisualizationType(result, "bfs"));
    }

    @PostMapping("/traversal/dfs")
    @Operation(summary = "Depth-First Search", description = "Traverse the graph using DFS starting from the first vertex")
    public ResponseEntity<AlgorithmResult> dfs(@Valid @RequestBody AlgorithmRequest request) {
        AlgorithmResult result = traversalService.dfs(
                request.getGraphId(),
                request.getSourceVertex()
        );
        return ResponseEntity.ok(withVisualizationType(result, "dfs"));
    }

    // ============== Available Algorithms ==============

    @GetMapping("/available")
    @Operation(summary = "List available algorithms", description = "Merge built-in algorithms (always available) with APPROVED contributed algorithms")
    public ResponseEntity<List<Map<String, Object>>> getAvailableAlgorithms() {
        // 1. Built-in algorithms (from code registry — always available)
        List<Map<String, Object>> result = new ArrayList<>(builtinAlgorithmRegistry.getBuiltins());

        // 2. Contributed + APPROVED algorithms (from DB — graceful degradation)
        try {
            List<AlgorithmDefinition> contributed = algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED);
            for (AlgorithmDefinition def : contributed) {
                try {
                    // Only include CONTRIBUTED entries (BUILTIN rows may still exist in DB from legacy seeding)
                    if (def.getSource() != AlgorithmSource.CONTRIBUTED) {
                        continue;
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    String slug = def.getName().toLowerCase().replaceAll("\\s+", "-");
                    item.put("slug", slug);
                    item.put("id", def.getId());
                    item.put("name", def.getName());
                    String normalizedCategory = def.getCategory() == null ? "OTHER" : def.getCategory().toUpperCase().replace(" ", "_");
                    item.put("category", normalizedCategory);
                    item.put("timeComplexity", def.getTimeComplexity());
                    item.put("spaceComplexity", def.getSpaceComplexity());
                    item.put("source", "CONTRIBUTED");

                    List<InputParameter> mergedParams = builtinAlgorithmRegistry
                            .mergeCategoryInputParameters(normalizedCategory, def.getInputParameters());

                    boolean needsSource = false;
                    boolean needsTarget = false;
                    for (InputParameter p : mergedParams) {
                        if ("sourceVertex".equals(p.getName()) || "source".equals(p.getName())) {
                            needsSource = true;
                        }
                        if ("targetVertex".equals(p.getName()) || "target".equals(p.getName())) {
                            needsTarget = true;
                        }
                    }
                    item.put("needsSourceVertex", needsSource);
                    item.put("needsTargetVertex", needsTarget);
                    item.put("inputParameters", mergedParams);
                    result.add(item);
                } catch (Exception e) {
                    // Skip only this algorithm (e.g. malformed JSON column) — keep the others
                    log.warn("Skipping contributed algorithm '{}' (id={}): {}", def.getName(), def.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            // Graceful degradation: DB unavailable — still return built-ins
            log.warn("Could not fetch contributed algorithms list from DB: {}", e.getMessage());
        }

        return ResponseEntity.ok(result);
    }

private List<String> builtinSlugs(String category) {
        return builtinAlgorithmRegistry.getBuiltins().stream()
                .filter(m -> category.equals(m.get("category")))
                .map(m -> (String) m.get("slug"))
                .toList();
    }

    // ============== Helper Methods ==============


    // ponytail: mirrors Dispatcher.executeBuiltin() forwarding pattern (AlgorithmExecutionDispatcher.java:145-146).
    // Dedicated endpoints call services directly (which don't set visualizationType), so we enrich here.
    private AlgorithmResult withVisualizationType(AlgorithmResult result, String builtinServiceName) {
        if (result != null && result.getVisualizationType() == null) {
            algorithmDefinitionRepository.findByBuiltinServiceName(builtinServiceName)
                    .ifPresent(def -> result.setVisualizationType(def.getVisualizationType()));
        }
        return result;
    }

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
    @PreAuthorize("hasAnyRole('USER', 'CONTRIBUTOR')")
    @Operation(summary = "Execute an algorithm", description = "Run any algorithm (builtin or contributed) on a graph, with step-by-step results")
    public ResponseEntity<AlgorithmResult> executeAlgorithm(@Valid @RequestBody AlgorithmExecuteRequest request) {
        AlgorithmResult result = algorithmExecutionDispatcher.execute(request);
        return ResponseEntity.ok(result);
    }
}