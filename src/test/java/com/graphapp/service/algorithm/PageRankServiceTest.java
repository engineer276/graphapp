package com.graphapp.service.algorithm;

import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DefaultUndirectedGraph;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageRankServiceTest {

    private Map<String, Double> pagerank(Graph<String, DefaultEdge> g) {
        return new PageRankService(null, null).calculatePageRankOnGraph(g, 0.85, 100);
    }

    private Graph<String, DefaultEdge> chain() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (String v : new String[]{"A", "B", "C"}) {
            g.addVertex(v);
        }
        g.addEdge("A", "B");
        g.addEdge("B", "C");
        return g;
    }

    @Test
    void chainGraphMiddleVertexRanksHighest() {
        Map<String, Double> pr = pagerank(chain());
        assertTrue(pr.get("B") > pr.get("A"));
        assertTrue(pr.get("B") > pr.get("C"));
    }

    @Test
    void starGraphCenterRanksHighest() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        g.addVertex("center");
        for (String leaf : new String[]{"L1", "L2", "L3", "L4"}) {
            g.addVertex(leaf);
            g.addEdge("center", leaf);
        }
        Map<String, Double> pr = pagerank(g);
        for (String leaf : new String[]{"L1", "L2", "L3", "L4"}) {
            assertTrue(pr.get("center") > pr.get(leaf));
        }
    }

    @Test
    void triangleGraphScoresAreEqual() {
        Graph<String, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (String v : new String[]{"A", "B", "C"}) {
            g.addVertex(v);
        }
        g.addEdge("A", "B");
        g.addEdge("B", "C");
        g.addEdge("C", "A");
        Map<String, Double> pr = pagerank(g);
        assertEquals(pr.get("A"), pr.get("B"), 1e-9);
        assertEquals(pr.get("B"), pr.get("C"), 1e-9);
        assertEquals(pr.get("C"), pr.get("A"), 1e-9);
    }
}
