package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.AlgorithmStep;
import com.graphapp.model.Graph;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.Graphs;
import org.jgrapht.graph.DefaultEdge;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TraversalService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    /**
     * Perform BFS traversal starting from the first vertex (or a specific vertex if sourceLabel is provided).
     * Tracks the queue (frontier) at each step for step-by-step visualization.
     */
    @Transactional(readOnly = true)
    public AlgorithmResult bfs(Long graphId, String sourceLabel) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultEdge> jgraph = converter.toSimpleGraph(graph);

            if (jgraph.vertexSet().isEmpty()) {
                return buildErrorResult("BFS", "Graph is empty");
            }

            // Determine start vertex
            String start = (sourceLabel != null && jgraph.containsVertex(sourceLabel))
                    ? sourceLabel
                    : jgraph.vertexSet().iterator().next();

            long startTime = System.currentTimeMillis();

            boolean isDirected = jgraph.getType().isDirected();
            List<String> visited = new ArrayList<>();
            Set<String> visitedSet = new HashSet<>(); // O(1) membership check
            Deque<String> queue = new ArrayDeque<>();
            Set<String> queued = new LinkedHashSet<>(); // tracks vertices already enqueued to prevent duplicates
            Map<String, String> parentMap = new HashMap<>();
            List<AlgorithmStep> steps = new ArrayList<>();

            queue.add(start);
            queued.add(start);

            while (!queue.isEmpty()) {
                String vertex = queue.poll();
                visited.add(vertex);
                visitedSet.add(vertex);

                String parent = parentMap.get(vertex);

                Map<String, Object> stepData = new HashMap<>();
                stepData.put("stepNumber", visited.size());
                stepData.put("frontier", new ArrayList<>(queue));

                String description;
                if (parent != null) {
                    description = "Bước " + visited.size() + ": " + parent + " → " + vertex
                            + " | Hàng chờ: [" + String.join(", ", queue) + "]";
                    steps.add(AlgorithmStep.builder()
                            .type("VISIT")
                            .fromNodeId(parent)
                            .toNodeId(vertex)
                            .data(stepData)
                            .description(description)
                            .build());
                } else {
                    description = "Bước " + visited.size() + ": Bắt đầu từ " + vertex
                            + " | Hàng chờ: [" + String.join(", ", queue) + "]";
                    steps.add(AlgorithmStep.builder()
                            .type("START")
                            .nodeId(vertex)
                            .data(stepData)
                            .description(description)
                            .build());
                }

                for (DefaultEdge edge : jgraph.edgesOf(vertex)) {
                    String neighbor = Graphs.getOppositeVertex(jgraph, edge, vertex);
                    // For directed graphs, only follow outgoing edges
                    if (isDirected && !jgraph.getEdgeSource(edge).equals(vertex)) {
                        continue;
                    }
                    if (!visitedSet.contains(neighbor) && !queued.contains(neighbor)) {
                        queue.add(neighbor);
                        queued.add(neighbor);
                        parentMap.put(neighbor, vertex);
                    }
                }
            }

            long executionTime = System.currentTimeMillis() - startTime;

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("vertices", jgraph.vertexSet().size());
            statistics.put("edges", jgraph.edgeSet().size());
            statistics.put("visitedCount", visited.size());
            statistics.put("startVertex", start);
            statistics.put("traversalOrder", visited);

            return AlgorithmResult.builder()
                    .algorithmName("BFS")
                    .executionTimeMs(executionTime)
                    .result(visited)
                    .path(visited)
                    .steps(steps)
                    .statistics(statistics)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing BFS for graph {}", graphId, e);
            String message = e.getMessage();
            if (message == null || message.isBlank()) {
                message = "Internal error: " + e.getClass().getSimpleName();
            }
            return buildErrorResult("BFS", message);
        }
    }

    /**
     * Perform DFS traversal starting from the first vertex (or a specific vertex if sourceLabel is provided).
     * Tracks the recursion stack at each step for step-by-step visualization.
     */
    @Transactional(readOnly = true)
    public AlgorithmResult dfs(Long graphId, String sourceLabel) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultEdge> jgraph = converter.toSimpleGraph(graph);

            if (jgraph.vertexSet().isEmpty()) {
                return buildErrorResult("DFS", "Graph is empty");
            }

            String start = (sourceLabel != null && jgraph.containsVertex(sourceLabel))
                    ? sourceLabel
                    : jgraph.vertexSet().iterator().next();

            long startTime = System.currentTimeMillis();

            boolean isDirected = jgraph.getType().isDirected();
            List<String> visited = new ArrayList<>();
            Set<String> visitedSet = new HashSet<>();
            List<AlgorithmStep> steps = new ArrayList<>();

            Deque<Object[]> stack = new ArrayDeque<>();
            Map<String, String> parentMap = new HashMap<>();

            // Frame: [vertex, edgeIterator] — null iterator means "first visit, process before iterating children"
            stack.push(new Object[]{start, null});

            while (!stack.isEmpty()) {
                Object[] frame = stack.peek();
                @SuppressWarnings("unchecked")
                Iterator<DefaultEdge> edgeIter = (Iterator<DefaultEdge>) frame[1];
                String vertex = (String) frame[0];

                if (edgeIter == null) {
                    if (visitedSet.contains(vertex)) {
                        stack.pop();
                        continue;
                    }
                    visitedSet.add(vertex);
                    visited.add(vertex);

                    String parent = parentMap.get(vertex);

                    List<String> stackTrace = new ArrayList<>();
                    for (Object[] f : stack) {
                        stackTrace.add((String) f[0]);
                    }

                    Map<String, Object> stepData = new HashMap<>();
                    stepData.put("stepNumber", visited.size());
                    stepData.put("stack", stackTrace);

                    if (parent != null) {
                        stepData.put("fromNode", parent);
                        stepData.put("toNode", vertex);
                        steps.add(AlgorithmStep.builder()
                                .type("VISIT")
                                .fromNodeId(parent)
                                .toNodeId(vertex)
                                .data(stepData)
                                .description("Bước " + visited.size() + ": " + parent + " → " + vertex
                                        + " | Stack: [" + String.join(", ", stackTrace) + "]")
                                .build());
                    } else {
                        steps.add(AlgorithmStep.builder()
                                .type("START")
                                .nodeId(vertex)
                                .data(stepData)
                                .description("Bước " + visited.size() + ": Bắt đầu từ " + vertex
                                        + " | Stack: [" + String.join(", ", stackTrace) + "]")
                                .build());
                    }

                    List<DefaultEdge> edges = new ArrayList<>();
                    for (DefaultEdge edge : jgraph.edgesOf(vertex)) {
                        String neighbor = Graphs.getOppositeVertex(jgraph, edge, vertex);
                        if (isDirected && !jgraph.getEdgeSource(edge).equals(vertex)) {
                            continue;
                        }
                        if (!visitedSet.contains(neighbor) && !parentMap.containsKey(neighbor)) {
                            edges.add(edge);
                            parentMap.put(neighbor, vertex);
                        }
                    }
                    Collections.reverse(edges); // stack pops most-recently-pushed first, so reverse for natural order
                    frame[1] = edges.iterator();
                } else {
                    if (edgeIter.hasNext()) {
                        DefaultEdge edge = edgeIter.next();
                        String neighbor = Graphs.getOppositeVertex(jgraph, edge, vertex);
                        if (!visitedSet.contains(neighbor)) {
                            stack.push(new Object[]{neighbor, null});
                        }
                    } else {
                        stack.pop(); // all neighbors processed, backtrack

                        if (!stack.isEmpty()) {
                            String currentTop = (String) stack.peek()[0];
                            List<String> stackTrace = new ArrayList<>();
                            for (Object[] f : stack) {
                                stackTrace.add((String) f[0]);
                            }
                            Map<String, Object> btData = new HashMap<>();
                            btData.put("stack", stackTrace);
                            steps.add(AlgorithmStep.builder()
                                    .type("BACKTRACK")
                                    .fromNodeId(vertex)
                                    .toNodeId(currentTop)
                                    .data(btData)
                                    .description("Backtrack: " + vertex + " → " + currentTop
                                            + " | Stack: [" + String.join(", ", stackTrace) + "]")
                                    .build());
                        }
                    }
                }
            }

            long executionTime = System.currentTimeMillis() - startTime;

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("vertices", jgraph.vertexSet().size());
            statistics.put("edges", jgraph.edgeSet().size());
            statistics.put("visitedCount", visited.size());
            statistics.put("startVertex", start);
            statistics.put("traversalOrder", visited);

            return AlgorithmResult.builder()
                    .algorithmName("DFS")
                    .executionTimeMs(executionTime)
                    .result(visited)
                    .path(visited)
                    .steps(steps)
                    .statistics(statistics)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing DFS for graph {}", graphId, e);
            String message = e.getMessage();
            if (message == null || message.isBlank()) {
                message = "Internal error: " + e.getClass().getSimpleName();
            }
            return buildErrorResult("DFS", message);
        }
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
