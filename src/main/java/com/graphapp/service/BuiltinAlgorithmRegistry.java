package com.graphapp.service;

import com.graphapp.model.InputParameter;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    /**
     * Category-standard input parameters, shared by ALL algorithms in a category
     * (built-in and contributed). This is the single source of truth so algorithms
     * in the same category always expose the same UI inputs.
     */
    private final Map<String, List<InputParameter>> categoryParams = new LinkedHashMap<>();

    @PostConstruct
    void init() {
        // SHORTEST_PATH — source + target vertex
        categoryParams.put("SHORTEST_PATH", List.of(
                InputParameter.builder().name("source").type("vertex").label("Source Vertex").build(),
                InputParameter.builder().name("target").type("vertex").label("Target Vertex").build()));

        // TRAVERSAL — source vertex only
        categoryParams.put("TRAVERSAL", List.of(
                InputParameter.builder().name("source").type("vertex").label("Source Vertex").build()));

        // CENTRALITY — dampingFactor + maxIterations
        categoryParams.put("CENTRALITY", List.of(
                InputParameter.builder().name("dampingFactor").type("number").label("Damping Factor").defaultValue("0.85").build(),
                InputParameter.builder().name("maxIterations").type("number").label("Max Iterations").defaultValue("100").build()));

        // GRAPH_COLORING — number of colors (m)
        categoryParams.put("GRAPH_COLORING", List.of(
                InputParameter.builder().name("m").type("number").label("Number of Colors (m)").defaultValue("0").build()));

        // CONSTRAINT_PROGRAMMING — variable count + constraint types
        categoryParams.put("CONSTRAINT_PROGRAMMING", List.of(
                InputParameter.builder().name("variableCount").type("number").label("Number of Variables").defaultValue("10").build(),
                InputParameter.builder().name("constraintTypes").type("string").label("Constraint Types (comma-separated)").defaultValue("all-diff,less-than,greater-than").build()));

        // CONSTRAINED_CLUSTERING — cannotLinkGraphId
        categoryParams.put("CONSTRAINED_CLUSTERING", List.of(
                InputParameter.builder().name("cannotLinkGraphId").type("graph").label("CANNOT-LINK Graph (H)").build()));

        builtins.add(entry("dijkstra", "Dijkstra Shortest Path", "SHORTEST_PATH",
                "O((V+E) log V)", "O(V)", true, true, categoryParams.get("SHORTEST_PATH")));
        builtins.add(entry("bellman-ford", "Bellman-Ford", "SHORTEST_PATH",
                "O(VE)", "O(V)", true, true, categoryParams.get("SHORTEST_PATH")));
        builtins.add(entry("a-star", "A* Search", "SHORTEST_PATH",
                "O(E)", "O(V)", true, true, categoryParams.get("SHORTEST_PATH")));
        builtins.add(entry("kruskal", "Kruskal MST", "MINIMUM_SPANNING_TREE",
                "O(E log E)", "O(V)", false, false, List.of()));
        builtins.add(entry("prim", "Prim MST", "MINIMUM_SPANNING_TREE",
                "O((V+E) log V)", "O(V)", false, false, List.of()));
        builtins.add(entry("bfs", "Breadth-First Search", "TRAVERSAL",
                "O(V+E)", "O(V)", false, false, categoryParams.get("TRAVERSAL")));
        builtins.add(entry("dfs", "Depth-First Search", "TRAVERSAL",
                "O(V+E)", "O(V)", false, false, categoryParams.get("TRAVERSAL")));
        builtins.add(entry("pagerank", "PageRank", "CENTRALITY",
                "O(E k)", "O(V)", false, false, categoryParams.get("CENTRALITY")));
        builtins.add(entry("max-clique", "Max Clique", "CLIQUE",
                "O(2^V) (worst case)", "O(2^V)", false, false, List.of()));
        builtins.add(entry("graph-coloring", "Graph Coloring", "GRAPH_COLORING",
                "O(V²+VE)", "O(V)", false, false, categoryParams.get("GRAPH_COLORING")));
        builtins.add(entry("louvain-community", "Label Propagation Community Detection", "COMMUNITY_DETECTION",
                "O(E) per iteration", "O(V)", false, false, List.of()));
        builtins.add(entry("cp-solver", "CP Solver", "CONSTRAINT_PROGRAMMING",
                "O(d^n) (worst case)", "O(n)", false, false, categoryParams.get("CONSTRAINT_PROGRAMMING")));
        builtins.add(entry("cc++", "CC++ Constrained Clustering", "CONSTRAINED_CLUSTERING",
                "O(V+E) α(V)", "O(V)", false, false, categoryParams.get("CONSTRAINED_CLUSTERING")));
    }

    /**
     * Returns the standard input parameters shared by every algorithm in the given
     * category, or an empty list for categories with no standard inputs.
     */
    public List<InputParameter> getCategoryInputParameters(String category) {
        return categoryParams.getOrDefault(category, List.of());
    }

    /**
     * Merges category-standard params (first, win on name collision) with an
     * algorithm's own declared extras. A null {@code declared} means no extras.
     */
    public List<InputParameter> mergeCategoryInputParameters(String category, List<InputParameter> declared) {
        List<InputParameter> merged = new ArrayList<>(getCategoryInputParameters(category));
        if (declared == null) {
            return merged;
        }
        Set<String> present = new HashSet<>();
        for (InputParameter p : merged) {
            present.add(p.getName());
        }
        for (InputParameter p : declared) {
            if (present.add(p.getName())) {
                merged.add(p);
            }
        }
        return merged;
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
     * Returns built-in algorithms filtered to the given category.
     */
    public List<Map<String, Object>> getBuiltinsByCategory(String category) {
        return builtins.stream()
                .filter(m -> category.equals(m.get("category")))
                .toList();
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
