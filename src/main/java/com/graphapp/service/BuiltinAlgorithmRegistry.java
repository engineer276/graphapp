package com.graphapp.service;

import com.graphapp.model.InputParameter;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Central registry of all built-in (system) algorithm metadata.
 * <p>
 * This replaces DB-stored BUILTIN rows. Built-in algorithms are always available
 * because they are hard-coded Spring services (ShortestPathService, MSTService, etc.)
 * and their metadata lives here, not in the database.
 * <p>
 * Contributed algorithms live in the DB and are filtered by APPROVED status separately.
 */
@Component
public class BuiltinAlgorithmRegistry {

    private final List<Map<String, Object>> builtins = new ArrayList<>();

    @PostConstruct
    void init() {
        // SHORTEST_PATH — source + target vertex
        List<InputParameter> shortestPathParams = List.of(
                InputParameter.builder().name("source").type("vertex").label("Source Vertex").build(),
                InputParameter.builder().name("target").type("vertex").label("Target Vertex").build());

        // TRAVERSAL — source vertex only
        List<InputParameter> traversalParams = List.of(
                InputParameter.builder().name("source").type("vertex").label("Source Vertex").build());

        // CENTRALITY — dampingFactor + maxIterations
        List<InputParameter> centralityParams = List.of(
                InputParameter.builder().name("dampingFactor").type("number").label("Damping Factor").defaultValue("0.85").build(),
                InputParameter.builder().name("maxIterations").type("number").label("Max Iterations").defaultValue("100").build());

        // GRAPH_COLORING — number of colors (m)
        List<InputParameter> coloringParams = List.of(
                InputParameter.builder().name("m").type("number").label("Number of Colors (m)").defaultValue("0").build());

        builtins.add(entry("dijkstra", "Dijkstra Shortest Path", "SHORTEST_PATH",
                "O((V+E) log V)", "O(V)", true, true, shortestPathParams));
        builtins.add(entry("bellman-ford", "Bellman-Ford", "SHORTEST_PATH",
                "O(VE)", "O(V)", true, true, shortestPathParams));
        builtins.add(entry("a-star", "A* Search", "SHORTEST_PATH",
                "O(E)", "O(V)", true, true, shortestPathParams));
        builtins.add(entry("kruskal", "Kruskal MST", "MINIMUM_SPANNING_TREE",
                "O(E log E)", "O(V)", false, false, List.of()));
        builtins.add(entry("prim", "Prim MST", "MINIMUM_SPANNING_TREE",
                "O((V+E) log V)", "O(V)", false, false, List.of()));
        builtins.add(entry("bfs", "Breadth-First Search", "TRAVERSAL",
                "O(V+E)", "O(V)", false, false, traversalParams));
        builtins.add(entry("dfs", "Depth-First Search", "TRAVERSAL",
                "O(V+E)", "O(V)", false, false, traversalParams));
        builtins.add(entry("pagerank", "PageRank", "CENTRALITY",
                "O(E k)", "O(V)", false, false, centralityParams));
        builtins.add(entry("max-clique", "Max Clique", "CLIQUE",
                "O(2^V) (worst case)", "O(2^V)", false, false, List.of()));
        builtins.add(entry("graph-coloring", "Graph Coloring", "GRAPH_COLORING",
                "O(V²+VE)", "O(V)", false, false, coloringParams));
        builtins.add(entry("louvain-community", "Louvain Community Detection", "COMMUNITY_DETECTION",
                "O(E) per iteration", "O(V)", false, false, List.of()));
    }

    private static Map<String, Object> entry(String slug, String name, String category,
                                              String timeComplexity, String spaceComplexity,
                                              boolean needsSource, boolean needsTarget) {
        return entry(slug, name, category, timeComplexity, spaceComplexity, needsSource, needsTarget, List.of());
    }

    private static Map<String, Object> entry(String slug, String name, String category,
                                              String timeComplexity, String spaceComplexity,
                                              boolean needsSource, boolean needsTarget,
                                              List<InputParameter> inputParameters) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("slug", slug);
        item.put("name", name);
        item.put("category", category);
        item.put("timeComplexity", timeComplexity);
        item.put("spaceComplexity", spaceComplexity);
        item.put("source", "BUILTIN");
        item.put("needsSourceVertex", needsSource);
        item.put("needsTargetVertex", needsTarget);
        item.put("inputParameters", inputParameters);
        return item;
    }

    /**
     * Returns an unmodifiable view of all built-in algorithm entries.
     */
    public List<Map<String, Object>> getBuiltins() {
        return List.copyOf(builtins);
    }

    /**
     * Returns the set of slugs owned by built-in algorithms (for collision detection).
     */
    public java.util.Set<String> getBuiltinSlugs() {
        java.util.Set<String> slugs = new java.util.LinkedHashSet<>();
        for (Map<String, Object> entry : builtins) {
            slugs.add((String) entry.get("slug"));
        }
        return slugs;
    }
}
