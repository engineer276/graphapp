package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.Edge;
import com.graphapp.model.GraphType;
import com.graphapp.model.Vertex;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.DefaultUndirectedWeightedGraph;
import org.jgrapht.graph.DefaultDirectedWeightedGraph;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShortestPathServiceBellmanFordTest {

    @Mock
    private GraphRepository graphRepository;
    @Mock
    private JGraphTConverter converter;

    private ShortestPathService service;

    @BeforeEach
    void setup() {
        service = new ShortestPathService(graphRepository, converter);
    }

    private com.graphapp.model.Graph domainGraph(com.graphapp.model.GraphType type, String[][] edgeData) {
        com.graphapp.model.Graph g = com.graphapp.model.Graph.builder()
                .id(1L).name("test").type(type).weighted(true).build();
        g.setVertices(new ArrayList<>());
        g.setEdges(new ArrayList<>());
        Map<String, Vertex> vm = new LinkedHashMap<>();
        for (String[] ed : edgeData) {
            vm.computeIfAbsent(ed[0], l -> {
                Vertex v = Vertex.builder().label(l).graph(g).build();
                g.getVertices().add(v);
                return v;
            });
            vm.computeIfAbsent(ed[1], l -> {
                Vertex v = Vertex.builder().label(l).graph(g).build();
                g.getVertices().add(v);
                return v;
            });
        }
        for (String[] ed : edgeData) {
            g.getEdges().add(Edge.builder().source(vm.get(ed[0])).target(vm.get(ed[1]))
                    .weight(Double.parseDouble(ed[2])).graph(g).build());
        }
        return g;
    }

    private Graph<String, DefaultWeightedEdge> jgraphUndirected(com.graphapp.model.Graph g) {
        DefaultUndirectedWeightedGraph<String, DefaultWeightedEdge> jg =
                new DefaultUndirectedWeightedGraph<>(DefaultWeightedEdge.class);
        for (Vertex v : g.getVertices()) jg.addVertex(v.getLabel());
        for (Edge e : g.getEdges()) {
            DefaultWeightedEdge edge = jg.addEdge(e.getSource().getLabel(), e.getTarget().getLabel());
            jg.setEdgeWeight(edge, e.getWeight());
        }
        return jg;
    }

    private Graph<String, DefaultWeightedEdge> jgraphDirected(com.graphapp.model.Graph g) {
        DefaultDirectedWeightedGraph<String, DefaultWeightedEdge> jg =
                new DefaultDirectedWeightedGraph<>(DefaultWeightedEdge.class);
        for (Vertex v : g.getVertices()) jg.addVertex(v.getLabel());
        for (Edge e : g.getEdges()) {
            DefaultWeightedEdge edge = jg.addEdge(e.getSource().getLabel(), e.getTarget().getLabel());
            jg.setEdgeWeight(edge, e.getWeight());
        }
        return jg;
    }

    @Test
    void bellmanFord_undirectedRelaxesBothDirections() {
        com.graphapp.model.Graph g = domainGraph(com.graphapp.model.GraphType.UNDIRECTED,
                new String[][]{{"A", "B", "1.0"}, {"B", "C", "2.0"}, {"A", "C", "5.0"}});
        Graph<String, DefaultWeightedEdge> jg = jgraphUndirected(g);

        when(graphRepository.findById(1L)).thenReturn(Optional.of(g));
        when(converter.toJGraphT(g)).thenReturn(jg);

        AlgorithmResult result = service.bellmanFord(1L, "C", "A");

        assertTrue(result.isSuccess());
        assertEquals(List.of("C", "B", "A"), result.getPath());
        assertEquals(3.0, result.getTotalWeight(), 1e-9);

        // cross-check oracle: dijkstra must agree
        AlgorithmResult dijkstraResult = service.dijkstra(1L, "C", "A");
        assertTrue(dijkstraResult.isSuccess());
        assertEquals(result.getPath(), dijkstraResult.getPath());
        assertEquals(result.getTotalWeight(), dijkstraResult.getTotalWeight(), 1e-9);
    }

    @Test
    void bellmanFord_directedKeepsSingleDirection() {
        com.graphapp.model.Graph g = domainGraph(com.graphapp.model.GraphType.DIRECTED,
                new String[][]{{"A", "B", "1.0"}, {"B", "C", "2.0"}});
        Graph<String, DefaultWeightedEdge> jg = jgraphDirected(g);

        when(graphRepository.findById(1L)).thenReturn(Optional.of(g));
        when(converter.toJGraphT(g)).thenReturn(jg);

        AlgorithmResult result = service.bellmanFord(1L, "C", "A");

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("No path exists"));
    }

    @Test
    void bellmanFord_detectsNegativeCycle() {
        com.graphapp.model.Graph g = domainGraph(com.graphapp.model.GraphType.UNDIRECTED,
                new String[][]{{"A", "B", "-1.0"}, {"B", "C", "-1.0"}, {"C", "A", "-1.0"}});
        Graph<String, DefaultWeightedEdge> jg = jgraphUndirected(g);

        when(graphRepository.findById(1L)).thenReturn(Optional.of(g));
        when(converter.toJGraphT(g)).thenReturn(jg);

        AlgorithmResult result = service.bellmanFord(1L, "A", "B");

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().toLowerCase().contains("negative weight cycle"));
    }

    @Test
    void bellmanFord_noPathReturnsError() {
        com.graphapp.model.Graph g = domainGraph(com.graphapp.model.GraphType.UNDIRECTED,
                new String[][]{{"A", "B", "1.0"}});
        Vertex c = Vertex.builder().label("C").graph(g).build();
        g.getVertices().add(c);
        Graph<String, DefaultWeightedEdge> jg = jgraphUndirected(g);

        when(graphRepository.findById(1L)).thenReturn(Optional.of(g));
        when(converter.toJGraphT(g)).thenReturn(jg);

        AlgorithmResult result = service.bellmanFord(1L, "A", "C");

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("No path exists"));
    }
}
