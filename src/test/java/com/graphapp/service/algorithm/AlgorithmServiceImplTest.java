package com.graphapp.service.algorithm;

import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DefaultUndirectedGraph;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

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
}

class LouvainCommunityServiceImplTest {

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
        Map<String, Integer> comm = new LouvainCommunityServiceImpl(null, null).detectCommunities(twoTriangles());
        Set<Integer> communities = new HashSet<>(comm.values());
        assertEquals(2, communities.size());
        assertEquals(comm.get("A"), comm.get("B"));
        assertEquals(comm.get("D"), comm.get("E"));
        assertNotEquals(comm.get("A"), comm.get("D"));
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
        Map<String, Integer> comm = new LouvainCommunityServiceImpl(null, null).detectCommunities(g);
        assertEquals(comm.get("A"), comm.get("B"));
        assertEquals(comm.get("B"), comm.get("C"));
    }
}
