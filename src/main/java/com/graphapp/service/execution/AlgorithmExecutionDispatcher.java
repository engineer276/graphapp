package com.graphapp.service.execution;

import com.graphapp.dto.AlgorithmExecuteRequest;
import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.AlgorithmStep;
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
            CodeExecutionService codeExecutionService) {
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
    }

    public AlgorithmResult execute(AlgorithmExecuteRequest request) {
        try {
            AlgorithmDefinition definition = algorithmDefinitionRepository.findById(request.getAlgorithmId())
                    .orElseThrow(() -> new IllegalArgumentException("Algorithm not found: " + request.getAlgorithmId()));

            if (definition.getSource() == AlgorithmSource.BUILTIN) {
                return executeBuiltin(definition, request);
            }
            return executeContributed(definition, request.getGraphId());

        } catch (Exception e) {
            return AlgorithmResult.builder()
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }

    private AlgorithmResult executeBuiltin(AlgorithmDefinition definition, AlgorithmExecuteRequest request) {
        String builtin = definition.getBuiltinServiceName();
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
        return result;
    }

    private AlgorithmResult executeContributed(AlgorithmDefinition definition, Long graphId) {
        Optional<Graph> graphOpt = graphRepository.findById(graphId);
        String input = graphOpt.map(this::serializeGraph).orElse("");

        CodeExecutionResult exec = codeExecutionService.execute(
                definition.getLanguage(), definition.getSourceCode(), input);

        return AlgorithmResult.builder()
                .success(exec.isSuccess())
                .result(exec.getStdout())
                .errorMessage(exec.isSuccess() ? null : exec.getStderr())
                .steps(new ArrayList<>())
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
            case "bfs", "dfs" -> "O(V + E)";
            default -> null;
        };
    }

    private String serializeGraph(Graph graph) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"vertices\":[");
        List<Vertex> vertices = graph.getVertices();
        for (int i = 0; i < vertices.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\"").append(vertices.get(i).getLabel()).append("\"");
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
                    .append("\",\"weight\":")
                    .append(e.getWeight())
                    .append("}");
        }
        sb.append("]}");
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
