package com.graphapp.service.execution;

import com.graphapp.dto.AlgorithmExecuteRequest;
import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.AlgorithmStep;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.graphapp.dto.CodeExecutionResult;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.Edge;
import com.graphapp.model.Graph;
import com.graphapp.model.Vertex;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.repository.GraphRepository;
import com.graphapp.service.algorithm.GraphColoringService;
import com.graphapp.service.algorithm.LouvainCommunityService;
import com.graphapp.service.algorithm.MaxCliqueService;
import com.graphapp.service.algorithm.MSTService;
import com.graphapp.service.algorithm.PageRankService;
import com.graphapp.service.algorithm.ShortestPathService;
import com.graphapp.service.algorithm.TraversalService;
import com.graphapp.service.algorithm.CPSolverService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AlgorithmExecutionDispatcher {

    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;
    private final GraphRepository graphRepository;
    private final ShortestPathService shortestPathService;
    private final MSTService mstService;
    private final MaxCliqueService maxCliqueService;
    private final PageRankService pageRankService;
    private final GraphColoringService graphColoringService;
    private final LouvainCommunityService louvainCommunityService;
    private final TraversalService traversalService;
    private final CodeExecutionService codeExecutionService;
    private final CPSolverService cpsolverService;

    public AlgorithmExecutionDispatcher(
            AlgorithmDefinitionRepository algorithmDefinitionRepository,
            GraphRepository graphRepository,
            ShortestPathService shortestPathService,
            MSTService mstService,
            MaxCliqueService maxCliqueService,
            PageRankService pageRankService,
            GraphColoringService graphColoringService,
            LouvainCommunityService louvainCommunityService,
            TraversalService traversalService,
            CodeExecutionService codeExecutionService,
            CPSolverService cpsolverService) {
        this.algorithmDefinitionRepository = algorithmDefinitionRepository;
        this.graphRepository = graphRepository;
        this.shortestPathService = shortestPathService;
        this.mstService = mstService;
        this.maxCliqueService = maxCliqueService;
        this.pageRankService = pageRankService;
        this.graphColoringService = graphColoringService;
        this.louvainCommunityService = louvainCommunityService;
        this.traversalService = traversalService;
        this.codeExecutionService = codeExecutionService;
        this.cpsolverService = cpsolverService;
    }

    public AlgorithmResult execute(AlgorithmExecuteRequest request) {
        try {
            // ponytail: slug-only path bypasses DB lookup — builtin algorithms
            // don't always have a row in algorithm_definitions.
            if (request.getAlgorithmId() == null) {
                String slug = request.getSlug();
                if (slug == null || slug.isBlank()) {
                    throw new IllegalArgumentException("Algorithm ID or slug is required");
                }
                return executeBuiltin(slug, request);
            }

            AlgorithmDefinition definition = algorithmDefinitionRepository.findById(request.getAlgorithmId())
                    .orElseThrow(() -> new IllegalArgumentException("Algorithm not found: " + request.getAlgorithmId()));

            if (definition.getSource() == AlgorithmSource.BUILTIN) {
                return executeBuiltin(definition.getBuiltinServiceName(), request);
            }
            return executeContributed(definition, request);

        } catch (Exception e) {
            return AlgorithmResult.builder()
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }

    private AlgorithmResult executeBuiltin(String builtin, AlgorithmExecuteRequest request) {
        Long graphId = request.getGraphId();
        AlgorithmResult result;

        switch (builtin == null ? "" : builtin) {
            case "dijkstra" ->
                    result = shortestPathService.dijkstra(graphId, request.getSourceVertex(), request.getTargetVertex());
            case "bellman-ford" ->
                    result = shortestPathService.bellmanFord(graphId, request.getSourceVertex(), request.getTargetVertex());
            case "astar" ->
                    result = shortestPathService.aStar(graphId, request.getSourceVertex(), request.getTargetVertex());
            case "kruskal" -> result = mstService.kruskal(graphId);
            case "prim" -> result = mstService.prim(graphId);
            case "pagerank" -> {
                double damping = getDouble(request.getParameters(), "dampingFactor", 0.85);
                int iterations = getInt(request.getParameters(), "maxIterations", 20);
                result = pageRankService.calculatePageRank(graphId, damping, iterations);
            }
            case "maxclique" -> result = maxCliqueService.findMaxClique(graphId);
            case "graphcoloring" -> {
                int m = getInt(request.getParameters(), "m", 0);
                result = graphColoringService.color(graphId, m > 0 ? m : null);
            }
            case "louvain" -> result = louvainCommunityService.detect(graphId);
            case "cp-solver" -> result = cpsolverService.solve(graphId, request.getParameters());
            case "bfs" ->
                    result = traversalService.bfs(graphId, request.getSourceVertex());
            case "dfs" ->
                    result = traversalService.dfs(graphId, request.getSourceVertex());
            default -> {
                return AlgorithmResult.builder()
                        .success(false)
                        .errorMessage("Unknown builtin service: " + builtin)
                        .build();
            }
        }

        if (result.getSteps() == null || result.getSteps().isEmpty()) {
            List<AlgorithmStep> steps = buildStepsFromPath(result.getPath());
            if (steps.isEmpty() && result.getResult() instanceof List) {
                steps = buildStepsFromEdgeList((List<?>) result.getResult());
            }
            result.setSteps(steps);
        }
        result.setComplexity(complexityFor(builtin));
        // Forward visualizationType from definition
        algorithmDefinitionRepository.findByBuiltinServiceName(builtin)
                .ifPresent(def -> result.setVisualizationType(def.getVisualizationType()));
        return result;
    }

    private AlgorithmResult executeContributed(AlgorithmDefinition definition, AlgorithmExecuteRequest request) {
        Optional<Graph> graphOpt = graphRepository.findById(request.getGraphId());
        String input = graphOpt
                .map(g -> serializeGraph(g, request.getSourceVertex(), request.getTargetVertex()))
                .orElse("");

        // Contributed submissions store code in source_code, but legacy rows may only
        // have processing_logic — fall back like runTests does, and fail cleanly if neither.
        String source = definition.getSourceCode();
        if (source == null || source.isBlank()) {
            source = definition.getProcessingLogic();
        }
        if (source == null || source.isBlank()) {
            return AlgorithmResult.builder()
                    .success(false)
                    .errorMessage("No implementation code provided for algorithm '" + definition.getName() + "'")
                    .steps(new ArrayList<>())
                    .build();
        }

        long t0 = System.currentTimeMillis();
        CodeExecutionResult exec = codeExecutionService.execute(
                definition.getLanguage(), source, input);
        long execTime = System.currentTimeMillis() - t0;

        // ponytail: derive playback steps from contributed stdout JSON (mirrors executeBuiltin).
        // Priority: path → START/VISIT/END; edges|mst → ADD_EDGE; both absent → empty steps.
        ObjectMapper objectMapper = new ObjectMapper();
        JsonNode root = null;
        try {
            String stdout = exec.getStdout();
            if (stdout != null && !stdout.isBlank()) {
                root = objectMapper.readTree(stdout);
            }
        } catch (Exception ignored) {
            // non-JSON stdout → root stays null; steps/path below degrade to empty
        }

        List<String> extractedPath = null;
        List<String> extractedEdges = new ArrayList<>();
        Double extractedTotalWeight = null;
        Map<String, Object> extractedStatistics = null;
        if (root != null) {
            JsonNode pathNode = root.get("path");
            if (pathNode != null && pathNode.isArray() && pathNode.size() > 0) {
                extractedPath = new ArrayList<>();
                for (JsonNode n : pathNode) {
                    extractedPath.add(n.asText());
                }
            }
            JsonNode edgesNode = root.has("edges") ? root.get("edges") : root.get("mst");
            if (edgesNode != null && edgesNode.isArray()) {
                for (JsonNode e : edgesNode) {
                    if (e.isTextual()) {
                        extractedEdges.add(e.asText());
                    } else if (e.isObject() && e.has("from") && e.has("to")) {
                        long w = Math.round(e.path("weight").asDouble(1.0));
                        extractedEdges.add(e.get("from").asText() + "-" + e.get("to").asText() + " (" + w + ")");
                    }
                }
            }
            if (root.has("totalWeight")) {
                extractedTotalWeight = root.get("totalWeight").asDouble();
            }
            if (root.has("statistics") && root.get("statistics").isObject()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> stats = objectMapper.convertValue(root.get("statistics"), Map.class);
                extractedStatistics = stats;
            }
        }

        List<AlgorithmStep> steps = new ArrayList<>();
        if (root != null && root.has("steps") && root.get("steps").isArray()) {
            for (JsonNode step : root.get("steps")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> data = step.has("data")
                        ? objectMapper.convertValue(step.get("data"), Map.class)
                        : null;
                steps.add(AlgorithmStep.builder()
                        .type(step.has("type") ? step.get("type").asText() : null)
                        .nodeId(step.has("nodeId") ? step.get("nodeId").asText() : null)
                        .fromNodeId(step.has("fromNodeId") ? step.get("fromNodeId").asText() : null)
                        .toNodeId(step.has("toNodeId") ? step.get("toNodeId").asText() : null)
                        .weight(step.has("weight") ? step.get("weight").asDouble() : null)
                        .data(data)
                        .description(step.has("description") ? step.get("description").asText() : null)
                        .build());
            }
        } else if (extractedPath != null && !extractedPath.isEmpty()) {
            steps = buildStepsFromPath(extractedPath);
        } else if (!extractedEdges.isEmpty()) {
            steps = buildStepsFromEdgeList(extractedEdges);
        }

        return AlgorithmResult.builder()
                .success(root != null && exec.isSuccess())
                .algorithmName(definition.getName())
                .result(root != null ? root : exec.getStdout())
                .path(extractedPath)
                .totalWeight(extractedTotalWeight)
                .statistics(extractedStatistics)
                .executionTimeMs(execTime)
                .errorMessage(exec.isSuccess() ? null : exec.getStderr())
                .steps(steps)
                .source(exec.isSuccess() ? AlgorithmSource.CONTRIBUTED.name() : null)
                .visualizationType(definition.getVisualizationType())
                .build();
    }

    private List<AlgorithmStep> buildStepsFromPath(List<String> path) {
        List<AlgorithmStep> steps = new ArrayList<>();
        if (path == null || path.isEmpty()) {
            return steps;
        }
        steps.add(AlgorithmStep.builder()
                .type("START")
                .nodeId(path.get(0))
                .description("Bắt đầu từ đỉnh " + path.get(0))
                .build());
        for (int i = 1; i < path.size(); i++) {
            steps.add(AlgorithmStep.builder()
                    .type("VISIT")
                    .fromNodeId(path.get(i - 1))
                    .toNodeId(path.get(i))
                    .description("Duyệt cạnh từ " + path.get(i - 1) + " đến " + path.get(i))
                    .build());
        }
        steps.add(AlgorithmStep.builder()
                .type("END")
                .nodeId(path.get(path.size() - 1))
                .description("Đã đến đích " + path.get(path.size() - 1))
                .build());
        return steps;
    }

    // Build playback steps from an MST edge list (strings like "A-B (1.00)").
    private List<AlgorithmStep> buildStepsFromEdgeList(List<?> edges) {
        List<AlgorithmStep> steps = new ArrayList<>();
        for (int i = 0; i < edges.size(); i++) {
            String entry = String.valueOf(edges.get(i));
            java.util.regex.Matcher m = EDGE_PATTERN.matcher(entry);
            if (m.matches()) {
                String from = m.group(1);
                String to = m.group(2);
                steps.add(AlgorithmStep.builder()
                        .type("ADD_EDGE")
                        .fromNodeId(from)
                        .toNodeId(to)
                        .description("Thêm cạnh " + from + "-" + to + " vào cây khung (" + (i + 1) + "/" + edges.size() + ")")
                        .build());
            } else {
                steps.add(AlgorithmStep.builder()
                        .type("STEP")
                        .description(entry)
                        .build());
            }
        }
        return steps;
    }

    private static final java.util.regex.Pattern EDGE_PATTERN =
            java.util.regex.Pattern.compile("^(.+?)-(.+?)\\s*\\((.+?)\\)$");

    private String complexityFor(String builtin) {
        return switch (builtin) {
            case "dijkstra", "bellman-ford", "astar" -> "O((V + E) log V)";
            case "kruskal", "prim" -> "O(E log V)";
            case "pagerank" -> "O(V + E) per iteration";
            case "maxclique" -> "O(2^V) (worst case)";
            case "graphcoloring" -> "O(V^2 + E)";
            case "louvain" -> "O(E) per iteration";
            case "cp-solver" -> "O(d^n) (worst case)";
            case "bfs", "dfs" -> "O(V + E)";
            default -> null;
        };
    }

    private String serializeGraph(Graph graph, String sourceVertex, String targetVertex) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"vertices\":[");
        List<Vertex> vertices = graph.getVertices();
        for (int i = 0; i < vertices.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            // ADR-002: vertices are objects {id,label}; label used as both (sandbox contract)
            String label = vertices.get(i).getLabel();
            sb.append("{\"id\":\"").append(label).append("\",\"label\":\"").append(label).append("\"}");
        }
        sb.append("],\"edges\":[");
        List<Edge> edges = graph.getEdges();
        for (int i = 0; i < edges.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            Edge e = edges.get(i);
            sb.append("{\"from\":\"")
                    .append(e.getSource().getLabel())
                    .append("\",\"to\":\"")
                    .append(e.getTarget().getLabel())
                    .append("\"");
            Double w = e.getWeight();
            if (w != null) {
                sb.append(",\"weight\":").append(w);
            } else {
                sb.append(",\"weight\":1.0"); // ponytail: null weight → 1.0, avoid NPE/"null"
            }
            sb.append("}");
        }
        sb.append("]");
        if (sourceVertex != null && !sourceVertex.isBlank()) {
            sb.append(",\"source\":\"").append(sourceVertex).append("\"");
        }
        if (targetVertex != null && !targetVertex.isBlank()) {
            sb.append(",\"target\":\"").append(targetVertex).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    private double getDouble(Map<String, Object> params, String key, double fallback) {
        if (params == null || !params.containsKey(key)) {
            return fallback;
        }
        Object value = params.get(key);
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private int getInt(Map<String, Object> params, String key, int fallback) {
        if (params == null || !params.containsKey(key)) {
            return fallback;
        }
        Object value = params.get(key);
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
