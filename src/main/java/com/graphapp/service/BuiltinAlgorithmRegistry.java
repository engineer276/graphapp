package com.graphapp.service;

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
        builtins.add(entry("dijkstra", "Dijkstra Shortest Path", "SHORTEST_PATH",
                "O((V+E) log V)", "O(V)", true, true));
        builtins.add(entry("bellman-ford", "Bellman-Ford", "SHORTEST_PATH",
                "O(VE)", "O(V)", true, true));
        builtins.add(entry("a-star", "A* Search", "SHORTEST_PATH",
                "O(E)", "O(V)", true, true));
        builtins.add(entry("kruskal", "Kruskal MST", "MST",
                "O(E log E)", "O(V)", false, false));
        builtins.add(entry("prim", "Prim MST", "MST",
                "O((V+E) log V)", "O(V)", false, false));
        builtins.add(entry("bfs", "Breadth-First Search", "TRAVERSAL",
                "O(V+E)", "O(V)", false, false));
        builtins.add(entry("dfs", "Depth-First Search", "TRAVERSAL",
                "O(V+E)", "O(V)", false, false));
        builtins.add(entry("pagerank", "PageRank", "CENTRALITY",
                "O(E k)", "O(V)", false, false));
        builtins.add(entry("max-clique", "Max Clique", "CLIQUE",
                "O(2^V) (worst case)", "O(2^V)", false, false));
        builtins.add(entry("graph-coloring", "Graph Coloring", "GRAPH_COLORING",
                "O(V²+VE)", "O(V)", false, false));
        builtins.add(entry("louvain-community", "Louvain Community Detection", "COMMUNITY_DETECTION",
                "O(E) per iteration", "O(V)", false, false));
    }

    private static Map<String, Object> entry(String slug, String name, String category,
                                              String timeComplexity, String spaceComplexity,
                                              boolean needsSource, boolean needsTarget) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("slug", slug);
        item.put("name", name);
        item.put("category", category);
        item.put("timeComplexity", timeComplexity);
        item.put("spaceComplexity", spaceComplexity);
        item.put("source", "BUILTIN");
        item.put("needsSourceVertex", needsSource);
        item.put("needsTargetVertex", needsTarget);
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
