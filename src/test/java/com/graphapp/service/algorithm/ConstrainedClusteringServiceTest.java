package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.AlgorithmStep;
import com.graphapp.model.Edge;
import com.graphapp.model.Graph;
import com.graphapp.model.Vertex;
import com.graphapp.repository.GraphRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConstrainedClusteringServiceTest {

    @Mock
    private GraphRepository graphRepository;

    @InjectMocks
    private ConstrainedClusteringService service;

    // ── Test 1: Output format — vertex + cluster as string "0"/"1" ─────
    @Test
    void outputFormatHasVertexAndStringCluster() {
        Graph g = buildGraph(1L, List.of("A", "B", "C"),
                List.of(edge(0, 1, 1.0), edge(1, 2, 1.0)));
        when(graphRepository.findById(1L)).thenReturn(Optional.of(g));

        AlgorithmResult result = service.cluster(1L, null);
        assertTrue(result.isSuccess());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> data = (List<Map<String, Object>>) result.getResult();
        assertEquals(3, data.size());

        for (Map<String, Object> entry : data) {
            assertNotNull(entry.get("vertex"));
            assertNotNull(entry.get("cluster"));
            assertTrue(entry.get("cluster") instanceof String,
                    "cluster must be String, got " + entry.get("cluster").getClass());
            String cluster = (String) entry.get("cluster");
            assertTrue(cluster.equals("0") || cluster.equals("1"),
                    "cluster must be \"0\" or \"1\", got " + cluster);
        }
    }

    // ── Test 2: Fallback SC when cannotLinkGraphId=null ─────────────────
    @Test
    void fallbackSCWhenNoCannotLinkGraph() {
        // Two disconnected components: A-B and C-D → should split
        Graph g = buildGraph(1L, List.of("A", "B", "C", "D"),
                List.of(edge(0, 1, 1.0), edge(2, 3, 1.0)));
        when(graphRepository.findById(1L)).thenReturn(Optional.of(g));

        AlgorithmResult result = service.cluster(1L, null);
        assertTrue(result.isSuccess());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> data = (List<Map<String, Object>>) result.getResult();
        assertEquals(4, data.size());

        // A,B same cluster and C,D same cluster, different from A,B
        Map<String, String> clusterMap = new HashMap<>();
        for (Map<String, Object> e : data) {
            clusterMap.put((String) e.get("vertex"), (String) e.get("cluster"));
        }
        assertEquals(clusterMap.get("A"), clusterMap.get("B"), "A,B connected → same cluster");
        assertEquals(clusterMap.get("C"), clusterMap.get("D"), "C,D connected → same cluster");
        assertNotEquals(clusterMap.get("A"), clusterMap.get("C"), "Different components → different clusters");
    }

    // ── Test 3: Steps non-empty with ASSIGN_COMMUNITY for every vertex ──
    @Test
    void stepsContainAssignCommunityForAllVertices() {
        Graph g = buildGraph(1L, List.of("X", "Y"),
                List.of(edge(0, 1, 1.0)));
        when(graphRepository.findById(1L)).thenReturn(Optional.of(g));

        AlgorithmResult result = service.cluster(1L, null);
        assertTrue(result.isSuccess());
        assertNotNull(result.getSteps());
        assertFalse(result.getSteps().isEmpty());

        // Should have STEP types and ASSIGN_COMMUNITY for each vertex
        List<AlgorithmStep> steps = result.getSteps();
        long assignCount = steps.stream()
                .filter(s -> "ASSIGN_COMMUNITY".equals(s.getType()))
                .count();
        assertEquals(2, assignCount, "Must have ASSIGN_COMMUNITY for every vertex");

        // Each ASSIGN_COMMUNITY should have nodeId and data.community
        for (AlgorithmStep step : steps) {
            if ("ASSIGN_COMMUNITY".equals(step.getType())) {
                assertNotNull(step.getNodeId());
                assertNotNull(step.getData());
                Object community = step.getData().get("community");
                assertNotNull(community);
                assertTrue(community instanceof Integer);
            }
        }
    }

    // ── Test 4: graphId not found → success=false + errorMessage ────────
    @Test
    void nonExistentGraphIdReturnsFailure() {
        when(graphRepository.findById(999L)).thenReturn(Optional.empty());

        AlgorithmResult result = service.cluster(999L, null);
        assertFalse(result.isSuccess());
        assertNotNull(result.getErrorMessage());
        assertTrue(result.getErrorMessage().contains("999"));
    }

    // ── Test 5: CannotLink graph not found → failure ────────────────────
    @Test
    void nonExistentCannotLinkGraphIdReturnsFailure() {
        Graph g = buildGraph(1L, List.of("A", "B"),
                List.of(edge(0, 1, 1.0)));
        when(graphRepository.findById(1L)).thenReturn(Optional.of(g));
        when(graphRepository.findById(2L)).thenReturn(Optional.empty());

        AlgorithmResult result = service.cluster(1L, 2L);
        assertFalse(result.isSuccess());
        assertNotNull(result.getErrorMessage());
    }

    // ── Helpers ─────────────────────────────────────────────────────────

    private static Graph buildGraph(Long id, List<String> labels, List<TestEdge> edges) {
        Graph graph = Graph.builder()
                .id(id)
                .name("test-" + id)
                .weighted(true)
                .build();

        List<Vertex> vertices = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++) {
            Vertex v = Vertex.builder()
                    .id((long) (i + 1))
                    .label(labels.get(i))
                    .graph(graph)
                    .build();
            vertices.add(v);
        }
        graph.setVertices(vertices);

        List<Edge> edgeList = new ArrayList<>();
        for (int i = 0; i < edges.size(); i++) {
            TestEdge te = edges.get(i);
            Edge e = Edge.builder()
                    .id((long) (i + 1))
                    .source(vertices.get(te.src))
                    .target(vertices.get(te.tgt))
                    .weight(te.weight)
                    .graph(graph)
                    .build();
            edgeList.add(e);
        }
        graph.setEdges(edgeList);

        return graph;
    }

    private static TestEdge edge(int src, int tgt, double weight) {
        return new TestEdge(src, tgt, weight);
    }

    private static class TestEdge {
        final int src, tgt;
        final double weight;
        TestEdge(int src, int tgt, double weight) {
            this.src = src;
            this.tgt = tgt;
            this.weight = weight;
        }
    }
}
