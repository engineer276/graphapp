package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.Edge;
import com.graphapp.model.Graph;
import com.graphapp.model.GraphType;
import com.graphapp.model.Vertex;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraversalServiceTest {

    @Mock
    private GraphRepository graphRepository;

    private TraversalService traversalService;

    @BeforeEach
    void setup() {
        traversalService = new TraversalService(graphRepository, new JGraphTConverter());
    }

    // ---- helpers ----

    private Graph buildGraph(GraphType type, boolean weighted, String[] labels, String[][] edges) {
        Graph graph = Graph.builder()
                .id(1L)
                .type(type)
                .weighted(weighted)
                .vertices(new ArrayList<>())
                .edges(new ArrayList<>())
                .build();
        List<Vertex> vertices = new ArrayList<>();
        for (String label : labels) {
            Vertex v = Vertex.builder().label(label).build();
            vertices.add(v);
            graph.addVertex(v);
        }
        for (String[] edge : edges) {
            Vertex source = vertices.stream()
                    .filter(v -> v.getLabel().equals(edge[0])).findFirst().orElseThrow();
            Vertex target = vertices.stream()
                    .filter(v -> v.getLabel().equals(edge[1])).findFirst().orElseThrow();
            graph.addEdge(Edge.builder().source(source).target(target).weight(1.0).build());
        }
        return graph;
    }

    private void mockGraph(Graph graph) {
        when(graphRepository.findById(1L)).thenReturn(Optional.of(graph));
    }

    @SuppressWarnings("unchecked")
    private List<String> traversalOrder(AlgorithmResult result) {
        return (List<String>) result.getResult();
    }

    // ---- BFS ----

    @Test
    void bfsTraversesChainInBreadthFirstOrder() {
        mockGraph(buildGraph(GraphType.UNDIRECTED, false,
                new String[]{"A", "B", "C", "D"},
                new String[][]{{"A", "B"}, {"B", "C"}, {"C", "D"}}));

        AlgorithmResult result = traversalService.bfs(1L, "A");

        assertTrue(result.isSuccess());
        assertEquals(List.of("A", "B", "C", "D"), traversalOrder(result));
        assertEquals(4, result.getStatistics().get("visitedCount"));
        assertEquals("A", result.getStatistics().get("startVertex"));
    }

    @Test
    void bfsStartsFromSpecifiedSourceLabel() {
        mockGraph(buildGraph(GraphType.UNDIRECTED, false,
                new String[]{"A", "B", "C", "D"},
                new String[][]{{"A", "B"}, {"B", "C"}, {"C", "D"}}));

        AlgorithmResult result = traversalService.bfs(1L, "C");

        assertTrue(result.isSuccess());
        List<String> order = traversalOrder(result);
        assertEquals("C", order.get(0));
        assertEquals(4, order.size());
        assertEquals(4, result.getStatistics().get("visitedCount"));
    }

    @Test
    void bfsOnDirectedGraphOnlyFollowsOutgoingEdges() {
        // A -> B and C -> B : from A, C is never reachable (C only has an incoming edge)
        mockGraph(buildGraph(GraphType.DIRECTED, false,
                new String[]{"A", "B", "C"},
                new String[][]{{"A", "B"}, {"C", "B"}}));

        AlgorithmResult result = traversalService.bfs(1L, "A");

        assertTrue(result.isSuccess());
        assertEquals(List.of("A", "B"), traversalOrder(result));
    }

    @Test
    void bfsOnEmptyGraphReturnsError() {
        mockGraph(buildGraph(GraphType.UNDIRECTED, false, new String[]{}, new String[][]{}));

        AlgorithmResult result = traversalService.bfs(1L, "A");

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("empty"));
    }

    @Test
    void bfsProducesStartAndVisitStepsWithFrontierData() {
        mockGraph(buildGraph(GraphType.UNDIRECTED, false,
                new String[]{"A", "B", "C"},
                new String[][]{{"A", "B"}, {"B", "C"}}));

        AlgorithmResult result = traversalService.bfs(1L, "A");

        assertTrue(result.isSuccess());
        assertFalse(result.getSteps().isEmpty());
        assertEquals("START", result.getSteps().get(0).getType());
        assertTrue(result.getSteps().stream().anyMatch(s -> "VISIT".equals(s.getType())));
        // every step carries its queue/frontier snapshot
        assertTrue(result.getSteps().stream()
                .allMatch(s -> s.getData() != null && s.getData().containsKey("frontier")));
    }

    // ---- DFS ----

    @Test
    void dfsTraversesChainInDepthFirstOrder() {
        mockGraph(buildGraph(GraphType.UNDIRECTED, false,
                new String[]{"A", "B", "C", "D"},
                new String[][]{{"A", "B"}, {"B", "C"}, {"C", "D"}}));

        AlgorithmResult result = traversalService.dfs(1L, "A");

        assertTrue(result.isSuccess());
        assertEquals(List.of("A", "B", "C", "D"), traversalOrder(result));
        assertEquals(4, result.getStatistics().get("visitedCount"));
        assertEquals("A", result.getStatistics().get("startVertex"));
    }

    @Test
    void dfsStartsFromSpecifiedSourceLabel() {
        mockGraph(buildGraph(GraphType.UNDIRECTED, false,
                new String[]{"A", "B", "C", "D"},
                new String[][]{{"A", "B"}, {"B", "C"}, {"C", "D"}}));

        AlgorithmResult result = traversalService.dfs(1L, "C");

        assertTrue(result.isSuccess());
        List<String> order = traversalOrder(result);
        assertEquals("C", order.get(0));
        assertEquals(4, order.size());
    }

    @Test
    void dfsOnDirectedGraphOnlyFollowsOutgoingEdges() {
        mockGraph(buildGraph(GraphType.DIRECTED, false,
                new String[]{"A", "B", "C"},
                new String[][]{{"A", "B"}, {"C", "B"}}));

        AlgorithmResult result = traversalService.dfs(1L, "A");

        assertTrue(result.isSuccess());
        assertEquals(List.of("A", "B"), traversalOrder(result));
    }

    @Test
    void dfsOnEmptyGraphReturnsError() {
        mockGraph(buildGraph(GraphType.UNDIRECTED, false, new String[]{}, new String[][]{}));

        AlgorithmResult result = traversalService.dfs(1L, "A");

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("empty"));
    }

    @Test
    void bfsAndDfsVisitSameVertexSetOnUndirectedGraph() {
        mockGraph(buildGraph(GraphType.UNDIRECTED, false,
                new String[]{"A", "B", "C", "D", "E", "F"},
                new String[][]{{"A", "B"}, {"B", "C"}, {"C", "D"}, {"D", "E"}, {"E", "F"}, {"F", "A"}}));

        Set<String> bfsOrder = new LinkedHashSet<>(traversalOrder(traversalService.bfs(1L, "A")));
        Set<String> dfsOrder = new LinkedHashSet<>(traversalOrder(traversalService.dfs(1L, "A")));

        assertEquals(Set.of("A", "B", "C", "D", "E", "F"), bfsOrder);
        assertEquals(Set.of("A", "B", "C", "D", "E", "F"), dfsOrder);
    }
}
