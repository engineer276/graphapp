package com.graphapp.service.algorithm;

import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DefaultUndirectedGraph;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.graphapp.dto.AlgorithmStep;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphColoringServiceImplTest {

    private Graph<String, DefaultEdge> triangle() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        g.addVertex("A");
        g.addVertex("B");
        g.addVertex("C");
        g.addEdge("A", "B");
        g.addEdge("B", "C");
        g.addEdge("C", "A");
        return g;
    }

    @Test
    void colorsTriangleWithThreeColors() {
        Map<String, Integer> c = new GraphColoringServiceImpl(null, null).colorGraph(triangle());
        assertEquals(3, new HashSet<>(c.values()).size());
        assertNotEquals(c.get("A"), c.get("B"));
        assertNotEquals(c.get("B"), c.get("C"));
        assertNotEquals(c.get("C"), c.get("A"));
    }

    @Test
    void bipartiteGraphUsesTwoColors() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (String v : new String[]{"A", "B", "C", "D"}) {
            g.addVertex(v);
        }
        g.addEdge("A", "B");
        g.addEdge("B", "C");
        g.addEdge("C", "D");
        Map<String, Integer> c = new GraphColoringServiceImpl(null, null).colorGraph(g);
        assertEquals(2, new HashSet<>(c.values()).size());
    }

    // ===== M-Coloring (Backtracking) — GFG: https://www.geeksforgeeks.org/m-coloring-problem-backtracking-5/ =====

    private Graph<String, DefaultEdge> gfgSampleOne() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (String v : new String[]{"0", "1", "2", "3"}) {
            g.addVertex(v);
        }
        g.addEdge("0", "1");
        g.addEdge("0", "2");
        g.addEdge("0", "3");
        g.addEdge("1", "3");
        g.addEdge("2", "3");
        return g;
    }



    private Graph<String, DefaultEdge> k4() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (String v : new String[]{"A", "B", "C", "D"}) {
            g.addVertex(v);
        }
        g.addEdge("A", "B");
        g.addEdge("A", "C");
        g.addEdge("A", "D");
        g.addEdge("B", "C");
        g.addEdge("B", "D");
        g.addEdge("C", "D");
        return g;
    }

    private Graph<String, DefaultEdge> path4() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (String v : new String[]{"A", "B", "C", "D"}) {
            g.addVertex(v);
        }
        g.addEdge("A", "B");
        g.addEdge("B", "C");
        g.addEdge("C", "D");
        return g;
    }

    private Graph<String, DefaultEdge> cycle5() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (String v : new String[]{"A", "B", "C", "D", "E"}) {
            g.addVertex(v);
        }
        g.addEdge("A", "B");
        g.addEdge("B", "C");
        g.addEdge("C", "D");
        g.addEdge("D", "E");
        g.addEdge("E", "A");
        return g;
    }

    @Test
    void rejectsColoringTriangleWithTwoColors() {
        assertNull(new GraphColoringServiceImpl(null, null).colorGraph(triangle(), 2));
    }

    @Test
    void colorsGfgSampleWithThreeColors() {
        Map<String, Integer> c = new GraphColoringServiceImpl(null, null).colorGraph(gfgSampleOne(), 3);
        assertNotNull(c);
        assertEquals(3, new HashSet<>(c.values()).size());
        assertNotEquals(c.get("0"), c.get("1"));
    }

    @Test
    void rejectsColoringK4WithThreeColors() {
        assertNull(new GraphColoringServiceImpl(null, null).colorGraph(k4(), 3));
    }

    @Test
    void computesChromaticNumber() {
        GraphColoringServiceImpl svc = new GraphColoringServiceImpl(null, null);
        assertEquals(3, svc.chromaticNumber(triangle()));
        assertEquals(3, svc.chromaticNumber(gfgSampleOne()));
        assertEquals(4, svc.chromaticNumber(k4()));
        assertEquals(2, svc.chromaticNumber(path4()));
    }

    @Test
    void recordsAssignAndBacktrackSteps() {
        GraphColoringServiceImpl svc = new GraphColoringServiceImpl(null, null);
        List<AlgorithmStep> steps = new ArrayList<>();
        assertNotNull(svc.colorGraph(triangle(), 3, steps));
        assertEquals(3, steps.stream().filter(s -> "ASSIGN_COLOR".equals(s.getType())).count());

        List<AlgorithmStep> backtrackSteps = new ArrayList<>();
        assertNull(svc.colorGraph(cycle5(), 2, backtrackSteps));
        assertTrue(backtrackSteps.stream().anyMatch(s -> "BACKTRACK".equals(s.getType())));
    }

}

class LabelPropagationCommunityServiceImplTest {

    private Graph<String, DefaultEdge> twoTriangles() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (String v : new String[]{"A", "B", "C", "D", "E", "F"}) {
            g.addVertex(v);
        }
        g.addEdge("A", "B");
        g.addEdge("B", "C");
        g.addEdge("C", "A");
        g.addEdge("D", "E");
        g.addEdge("E", "F");
        g.addEdge("F", "D");
        return g;
    }

    @Test
    void separatesDisconnectedComponents() {
        Map<String, Integer> comm = new LabelPropagationCommunityServiceImpl(null, null).detectCommunities(twoTriangles());
        Set<Integer> communities = new HashSet<>(comm.values());
        assertEquals(2, communities.size());
        assertEquals(comm.get("A"), comm.get("B"));
        assertEquals(comm.get("D"), comm.get("E"));
        assertNotEquals(comm.get("A"), comm.get("D"));
        assertEquals(Set.of(0, 1), communities);
    }

    @Test
    void cohesiveTriangleGroupsTogether() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (String v : new String[]{"A", "B", "C", "H"}) {
            g.addVertex(v);
        }
        g.addEdge("A", "B");
        g.addEdge("B", "C");
        g.addEdge("C", "A");
        g.addEdge("A", "H");
        Map<String, Integer> comm = new LabelPropagationCommunityServiceImpl(null, null).detectCommunities(g);
        assertEquals(comm.get("A"), comm.get("B"));
        assertEquals(comm.get("B"), comm.get("C"));
        // Fixture converges to a SINGLE community ({0}); assert the consecutive-ID
        // invariant that holds for any fixture instead of a hardcoded set.
        Set<Integer> communities = new HashSet<>(comm.values());
        assertEquals(communities.size(), communities.stream().max(Integer::compare).orElse(-1) + 1);
        assertTrue(communities.contains(0));
    }

    @Test
    void recordsCommunityAssignmentSteps() {
        LabelPropagationCommunityServiceImpl svc = new LabelPropagationCommunityServiceImpl(null, null);
        List<AlgorithmStep> steps = new ArrayList<>();
        svc.detectCommunities(twoTriangles(), steps);
        assertFalse(steps.isEmpty());
        assertTrue(steps.stream().anyMatch(s ->
                "ASSIGN_COMMUNITY".equals(s.getType()) && s.getNodeId() != null && s.getData().containsKey("community")));
        assertTrue(steps.stream().anyMatch(s -> "ITERATION".equals(s.getType())));
    }

    @Test
    void nonContiguousLabelsAreRemapped() {
        Map<String, Integer> comm = new LabelPropagationCommunityServiceImpl(null, null).detectCommunities(twoTriangles());
        Set<Integer> communities = new HashSet<>(comm.values());
        assertEquals(2, communities.size());
        assertEquals(Set.of(0, 1), communities);
    }

    @Test
    void stepCommunitiesMatchFinalResult() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        // Path A-B-C-...-K-L, but vertices inserted in scrambled order so positional
        // labels don't follow the path: propagation needs multiple sweeps and
        // transient labels disappear from the final set.
        String[] path = {"A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L"};
        String[] insertion = {"A", "C", "E", "G", "I", "K", "L", "J", "H", "F", "D", "B"};
        for (String v : insertion) {
            g.addVertex(v);
        }
        for (int i = 0; i < path.length - 1; i++) {
            g.addEdge(path[i], path[i + 1]);
        }
        LabelPropagationCommunityServiceImpl svc = new LabelPropagationCommunityServiceImpl(null, null);
        List<AlgorithmStep> steps = new ArrayList<>();
        Map<String, Integer> comm = svc.detectCommunities(g, steps);
        List<AlgorithmStep> assignSteps = steps.stream()
                .filter(s -> "ASSIGN_COMMUNITY".equals(s.getType()))
                .toList();
        assertFalse(assignSteps.isEmpty());
        for (AlgorithmStep s : assignSteps) {
            Object c = s.getData().get("community");
            assertNotNull(c);
            assertTrue(c instanceof Integer);
            assertEquals(comm.get(s.getNodeId()), c);
            assertFalse(s.getDescription().contains("null"));
        }
    }
}
