package com.graphapp.util;

import com.graphapp.dto.GraphGenerationRequest;
import com.graphapp.model.Graph;
import com.graphapp.model.GraphModelType;
import com.graphapp.model.GraphType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphGeneratorTest {

    private final GraphGenerator generator = new GraphGenerator();

    @Test
    void randomModelGeneratesEdges() {
        Graph g = generator.generate(request(GraphType.UNDIRECTED, 10, 20, GraphModelType.RANDOM));
        assertEquals(10, g.getVertices().size());
        assertFalse(g.getEdges().isEmpty());
    }

    @Test
    void completeModelConnectsAllPairs() {
        int n = 6;
        Graph g = generator.generate(request(GraphType.UNDIRECTED, n, 0, GraphModelType.COMPLETE));
        assertEquals(n * (n - 1) / 2, g.getEdges().size());
    }

    @Test
    void gridModelGeneratesLatticeEdges() {
        Graph g = generator.generate(request(GraphType.UNDIRECTED, 12, 0, GraphModelType.GRID));
        assertEquals(12, g.getVertices().size());
        assertFalse(g.getEdges().isEmpty());
    }

    @Test
    void treeModelIsConnectedAndAcyclic() {
        Graph g = generator.generate(request(GraphType.UNDIRECTED, 15, 0, GraphModelType.TREE));
        assertEquals(14, g.getEdges().size());
    }

    @Test
    void barabasiAlbertBuildsScaleFreeGraph() {
        Graph g = generator.generate(request(GraphType.UNDIRECTED, 25, 0, GraphModelType.BARABASI_ALBERT));
        assertEquals(25, g.getVertices().size());
        assertFalse(g.getEdges().isEmpty());
    }

    @Test
    void wattsStrogatzBuildsSmallWorld() {
        Graph g = generator.generate(request(GraphType.UNDIRECTED, 20, 0, GraphModelType.WATTS_STROGATZ));
        assertEquals(20, g.getVertices().size());
        assertFalse(g.getEdges().isEmpty());
    }

    @Test
    void wattsStrogatzRewiringKeepsEveryLatticeEdge() {
        // half = k / 2 = 1 here, so the ring lattice holds exactly n edges;
        // rewiring must relocate each edge, never drop it.
        Graph g = generator.generate(request(GraphType.UNDIRECTED, 20, 0, GraphModelType.WATTS_STROGATZ));
        assertEquals(20, g.getEdges().size());
    }

    @Test
    void bipartiteModelCreatesCrossEdges() {
        Graph g = generator.generate(request(GraphType.UNDIRECTED, 10, 0, GraphModelType.BIPARTITE));
        assertEquals(10, g.getVertices().size());
        assertFalse(g.getEdges().isEmpty());
    }

    @Test
    void blanksNameDefaultsToGeneratedValue() {
        GraphGenerationRequest req = request(GraphType.UNDIRECTED, 5, 4, GraphModelType.RANDOM);
        req.setName("");
        Graph g = generator.generate(req);
        assertTrue(g.getName().startsWith("Graph-"));
    }

    @Test
    void modelTypeIsRecordedOnGraph() {
        Graph g = generator.generate(request(GraphType.DIRECTED, 8, 10, GraphModelType.GRID));
        assertEquals(GraphModelType.GRID, g.getModelType());
    }

    private GraphGenerationRequest request(GraphType type, int vertices, int edges, GraphModelType modelType) {
        GraphGenerationRequest r = new GraphGenerationRequest();
        r.setType(type);
        r.setVertexCount(vertices);
        r.setEdgeCount(edges);
        r.setModelType(modelType);
        r.setWeighted(false);
        r.setConnected(true);
        return r;
    }
}
