package com.graphapp.service;

import com.graphapp.model.InputParameter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BuiltinAlgorithmRegistryTest {

    private BuiltinAlgorithmRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new BuiltinAlgorithmRegistry();
        registry.init();
    }

    private Map<String, Object> findBuiltin(String slug) {
        return registry.getBuiltins().stream()
                .filter(e -> slug.equals(e.get("slug")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No builtin with slug: " + slug));
    }

    @SuppressWarnings("unchecked")
    private List<InputParameter> getParams(String slug) {
        return (List<InputParameter>) findBuiltin(slug).get("inputParameters");
    }

    @Test
    void dijkstraHasTwoVertexParams() {
        List<InputParameter> params = getParams("dijkstra");
        assertNotNull(params);
        assertEquals(2, params.size());
        assertEquals("source", params.get(0).getName());
        assertEquals("vertex", params.get(0).getType());
        assertEquals("Source Vertex", params.get(0).getLabel());
        assertEquals("target", params.get(1).getName());
        assertEquals("vertex", params.get(1).getType());
    }

    @Test
    void bellmanFordHasTwoVertexParams() {
        List<InputParameter> params = getParams("bellman-ford");
        assertNotNull(params);
        assertEquals(2, params.size());
        assertEquals("source", params.get(0).getName());
        assertEquals("target", params.get(1).getName());
    }

    @Test
    void aStarHasTwoVertexParams() {
        List<InputParameter> params = getParams("a-star");
        assertNotNull(params);
        assertEquals(2, params.size());
        assertEquals("source", params.get(0).getName());
        assertEquals("target", params.get(1).getName());
    }

    @Test
    void graphColoringHasMParam() {
        List<InputParameter> params = getParams("graph-coloring");
        assertNotNull(params);
        assertEquals(1, params.size());
        assertEquals("m", params.get(0).getName());
        assertEquals("number", params.get(0).getType());
        assertEquals("0", params.get(0).getDefaultValue());
    }

    @Test
    void bfsHasSingleSourceParam() {
        List<InputParameter> params = getParams("bfs");
        assertNotNull(params);
        assertEquals(1, params.size());
        assertEquals("source", params.get(0).getName());
        assertEquals("vertex", params.get(0).getType());
    }

    @Test
    void dfsHasSingleSourceParam() {
        List<InputParameter> params = getParams("dfs");
        assertNotNull(params);
        assertEquals(1, params.size());
        assertEquals("source", params.get(0).getName());
    }

    @Test
    void pagerankHasDampingAndIterations() {
        List<InputParameter> params = getParams("pagerank");
        assertNotNull(params);
        assertEquals(2, params.size());
        assertEquals("dampingFactor", params.get(0).getName());
        assertEquals("0.85", params.get(0).getDefaultValue());
        assertEquals("maxIterations", params.get(1).getName());
        assertEquals("100", params.get(1).getDefaultValue());
    }

    @Test
    void kruskalHasEmptyParams() {
        List<InputParameter> params = getParams("kruskal");
        assertNotNull(params);
        assertTrue(params.isEmpty());
    }

    @Test
    void primHasEmptyParams() {
        List<InputParameter> params = getParams("prim");
        assertNotNull(params);
        assertTrue(params.isEmpty());
    }

    @Test
    void maxCliqueHasEmptyParams() {
        List<InputParameter> params = getParams("max-clique");
        assertNotNull(params);
        assertTrue(params.isEmpty());
    }

    @Test
    void louvainHasEmptyParams() {
        List<InputParameter> params = getParams("louvain-community");
        assertNotNull(params);
        assertTrue(params.isEmpty());
    }

    @Test
    void allBuiltinsHaveInputParametersKey() {
        for (Map<String, Object> entry : registry.getBuiltins()) {
            assertTrue(entry.containsKey("inputParameters"),
                    "Missing inputParameters key on: " + entry.get("slug"));
            assertNotNull(entry.get("inputParameters"),
                    "inputParameters is null on: " + entry.get("slug"));
            assertTrue(entry.get("inputParameters") instanceof List,
                    "inputParameters is not a List on: " + entry.get("slug"));
        }
    }

    @Test
    void totalBuiltinCount() {
        assertEquals(12, registry.getBuiltins().size());
    }

    @Test
    void shortestPathCategoryHasSourceAndTarget() {
        List<InputParameter> params = registry.getCategoryInputParameters("SHORTEST_PATH");
        assertEquals(2, params.size());
        assertEquals("source", params.get(0).getName());
        assertEquals("target", params.get(1).getName());
        assertEquals("vertex", params.get(0).getType());
    }

    @Test
    void traversalCategoryHasSingleSource() {
        List<InputParameter> params = registry.getCategoryInputParameters("TRAVERSAL");
        assertEquals(1, params.size());
        assertEquals("source", params.get(0).getName());
    }

    @Test
    void unknownCategoryHasNoStandardParams() {
        assertTrue(registry.getCategoryInputParameters("CLIQUE").isEmpty());
    }

    @Test
    void mergeAddsMissingStandardVertexParamsToContributed() {
        List<InputParameter> merged = registry.mergeCategoryInputParameters("SHORTEST_PATH", List.of());
        assertEquals(2, merged.size());
        assertEquals("source", merged.get(0).getName());
        assertEquals("target", merged.get(1).getName());
    }

    @Test
    void mergeNullDeclaredReturnsStandardOnly() {
        List<InputParameter> merged = registry.mergeCategoryInputParameters("SHORTEST_PATH", null);
        assertEquals(2, merged.size());
    }

    @Test
    void mergeAppendsDeclaredExtras() {
        InputParameter extra = InputParameter.builder().name("heuristic").type("number").build();
        List<InputParameter> merged = registry.mergeCategoryInputParameters("SHORTEST_PATH", List.of(extra));
        assertEquals(3, merged.size());
        assertEquals("source", merged.get(0).getName());
        assertEquals("heuristic", merged.get(2).getName());
    }

    @Test
    void mergeStandardWinsOnNameCollision() {
        InputParameter customSource = InputParameter.builder().name("source").label("Custom Source").build();
        List<InputParameter> merged = registry.mergeCategoryInputParameters("SHORTEST_PATH", List.of(customSource));
        assertEquals(2, merged.size());
        assertEquals("Source Vertex", merged.get(0).getLabel());
    }
}
