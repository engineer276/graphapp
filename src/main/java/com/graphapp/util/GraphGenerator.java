package com.graphapp.util;

import com.graphapp.dto.GraphGenerationRequest;
import com.graphapp.model.Edge;
import com.graphapp.model.Graph;
import com.graphapp.model.GraphModelType;
import com.graphapp.model.GraphType;
import com.graphapp.model.Vertex;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class GraphGenerator {

    private static final Random random = new Random();

    /**
     * Generate a graph based on the requested model type.
     */
    public Graph generate(GraphGenerationRequest request) {
        GraphModelType modelType = request.getModelType() == null ? GraphModelType.RANDOM : request.getModelType();

        String name = request.getName();
        if (name == null || name.isBlank()) {
            name = "Graph-" + System.currentTimeMillis();
        }

        Graph graph = Graph.builder()
                .name(name)
                .type(request.getType())
                .weighted(request.isWeighted())
                .modelType(modelType)
                .layoutStyle(request.getLayoutStyle())
                .vertices(new ArrayList<>())
                .edges(new ArrayList<>())
                .build();

        generateVertices(graph, request.getVertexCount());

        switch (modelType) {
            case COMPLETE -> generateCompleteEdges(graph, request);
            case GRID -> generateGridEdges(graph, request);
            case TREE -> generateTreeEdges(graph, request);
            case BARABASI_ALBERT -> generateBarabasiAlbertEdges(graph, request);
            case WATTS_STROGATZ -> generateWattsStrogatzEdges(graph, request);
            case BIPARTITE -> generateBipartiteEdges(graph, request);
            case RANDOM -> generateRandomModelEdges(graph, request);
        }

        return graph;
    }

    /**
     * Generate a constraint graph for CSP problems.
     */
    public Graph generateConstraintGraph(int variableCount, List<String> constraintTypes) {
        Graph graph = Graph.builder()
                .name("Constraint Graph (" + variableCount + " variables)")
                .type(GraphType.UNDIRECTED)
                .weighted(true)
                .modelType(GraphModelType.RANDOM)
                .vertices(new ArrayList<>())
                .edges(new ArrayList<>())
                .build();

        List<Vertex> vertices = new ArrayList<>();
        for (int i = 0; i < variableCount; i++) {
            Map<String, Object> constraintData = new LinkedHashMap<>();
            List<Integer> domain = new ArrayList<>();
            for (int d = 1; d <= variableCount; d++) {
                domain.add(d);
            }
            constraintData.put("domain", domain);

            Vertex v = Vertex.builder()
                    .graph(graph)
                    .label("X" + (i + 1))
                    .positionX(100.0 + (i % 5) * 120)
                    .positionY(100.0 + (i / 5) * 120)
                    .constraintData(constraintData)
                    .build();
            vertices.add(v);
        }
        graph.setVertices(vertices);

        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i < variableCount - 1; i++) {
            String type = constraintTypes.get(random.nextInt(constraintTypes.size()));
            Map<String, Object> edgeConstraintData = new LinkedHashMap<>();
            edgeConstraintData.put("type", type);

            Edge e = Edge.builder()
                    .graph(graph)
                    .source(vertices.get(i))
                    .target(vertices.get(i + 1))
                    .weight(1.0)
                    .constraintData(edgeConstraintData)
                    .build();
            edges.add(e);
        }
        graph.setEdges(edges);

        return graph;
    }

    /**
     * Generate vertices with labels A, B, C... or V1, V2, V3...
     */
    private void generateVertices(Graph graph, int count) {
        for (int i = 0; i < count; i++) {
            String label = count <= 26 ?
                    String.valueOf((char) ('A' + i)) :
                    "V" + (i + 1);

            Vertex vertex = Vertex.builder()
                    .graph(graph)
                    .label(label)
                    .positionX(random.nextDouble() * 800)
                    .positionY(random.nextDouble() * 600)
                    .build();

            graph.getVertices().add(vertex);
        }
    }

    /**
     * RANDOM (Erdős–Rényi): optionally ensure connectivity via a spanning tree, then add random edges.
     */
    private void generateRandomModelEdges(Graph graph, GraphGenerationRequest request) {
        if (request.isConnected()) {
            generateSpanningTree(graph, request);
        }
        int targetEdges = request.getEdgeCount();
        int attempts = targetEdges * 3;
        while (graph.getEdges().size() < targetEdges && attempts > 0) {
            Vertex from = getRandomElement(graph.getVertices());
            Vertex to = getRandomElement(graph.getVertices());
            if (!from.equals(to) && !edgeExists(graph, from, to)) {
                addEdge(graph, from, to, request);
            }
            attempts--;
        }
    }

    /**
     * COMPLETE (K_n): connect every distinct pair of vertices.
     */
    private void generateCompleteEdges(Graph graph, GraphGenerationRequest request) {
        List<Vertex> vertices = graph.getVertices();
        int n = vertices.size();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                addEdge(graph, vertices.get(i), vertices.get(j), request);
            }
        }
    }

    /**
     * GRID: arrange vertices in a rows x cols lattice, connect orthogonal neighbours.
     */
    private void generateGridEdges(Graph graph, GraphGenerationRequest request) {
        List<Vertex> vertices = graph.getVertices();
        int n = vertices.size();
        int rows = (int) Math.round(Math.sqrt(n));
        int cols = (int) Math.ceil((double) n / rows);

        for (int i = 0; i < n; i++) {
            int r = i / cols;
            int c = i % cols;
            if (c + 1 < cols && (i + 1) < n) {
                addEdge(graph, vertices.get(i), vertices.get(i + 1), request);
            }
            if (r + 1 < rows) {
                int down = i + cols;
                if (down < n) {
                    addEdge(graph, vertices.get(i), vertices.get(down), request);
                }
            }
        }
    }

    /**
     * TREE: connect each new vertex to a random earlier vertex (random spanning tree).
     */
    private void generateTreeEdges(Graph graph, GraphGenerationRequest request) {
        List<Vertex> vertices = graph.getVertices();
        for (int i = 1; i < vertices.size(); i++) {
            Vertex from = vertices.get(i);
            Vertex to = vertices.get(random.nextInt(i));
            addEdge(graph, from, to, request);
        }
    }

    /**
     * BARABASI_ALBERT: preferential attachment.
     */
    private void generateBarabasiAlbertEdges(Graph graph, GraphGenerationRequest request) {
        List<Vertex> vertices = graph.getVertices();
        int n = vertices.size();
        int m = Math.max(1, Math.min(3, n - 1));

        // Initial connected core (m+1 nodes, complete)
        for (int i = 0; i <= m && i < n; i++) {
            for (int j = i + 1; j <= m && j < n; j++) {
                addEdge(graph, vertices.get(i), vertices.get(j), request);
            }
        }

        List<Integer> repeated = new ArrayList<>();
        for (int i = 0; i <= m && i < n; i++) {
            repeated.add(i);
            repeated.add(i);
        }

        for (int i = m + 1; i < n; i++) {
            Set<Integer> chosen = new HashSet<>();
            int attempts = 0;
            while (chosen.size() < m && attempts < m * 5) {
                int target = repeated.get(random.nextInt(repeated.size()));
                if (target != i && chosen.add(target)) {
                    addEdge(graph, vertices.get(i), vertices.get(target), request);
                    repeated.add(target);
                    repeated.add(i);
                }
                attempts++;
            }
        }
    }

    /**
     * WATTS_STROGATZ: ring lattice then rewire each edge with probability p.
     */
    private void generateWattsStrogatzEdges(Graph graph, GraphGenerationRequest request) {
        List<Vertex> vertices = graph.getVertices();
        int n = vertices.size();
        if (n < 3) {
            generateTreeEdges(graph, request);
            return;
        }
        int k = Math.max(2, Math.min(request.getEdgeCount() / Math.max(1, n), n - 1));
        double p = 0.3;

        List<Edge> lattice = new ArrayList<>();
        int half = k / 2;
        for (int i = 0; i < n; i++) {
            for (int j = 1; j <= half; j++) {
                int target = (i + j) % n;
                Edge edge = Edge.builder()
                        .graph(graph)
                        .source(vertices.get(i))
                        .target(vertices.get(target))
                        .weight(1.0)
                        .build();
                lattice.add(edge);
            }
        }

        for (Edge edge : lattice) {
            if (random.nextDouble() < p) {
                Vertex from = edge.getSource();
                Vertex to;
                int guard = 0;
                do {
                    to = getRandomElement(vertices);
                    guard++;
                } while ((to.equals(from) || edgeExists(graph, from, to)) && guard < 10);
                if (!to.equals(from) && !edgeExists(graph, from, to)) {
                    addEdge(graph, from, to, request);
                } else {
                    // no valid rewire target found within the guard budget: keep the lattice edge
                    addEdge(graph, edge.getSource(), edge.getTarget(), request);
                }
            } else {
                addEdge(graph, edge.getSource(), edge.getTarget(), request);
            }
        }
    }

    /**
     * BIPARTITE: split vertices into two partitions, add random edges between them.
     */
    private void generateBipartiteEdges(Graph graph, GraphGenerationRequest request) {
        List<Vertex> vertices = graph.getVertices();
        int n = vertices.size();
        int split = n / 2;
        if (split == 0) {
            generateTreeEdges(graph, request);
            return;
        }
        int degree = Math.max(1, request.getEdgeCount() / Math.max(1, split));
        for (int i = 0; i < split; i++) {
            Vertex a = vertices.get(i);
            Set<Integer> targets = new HashSet<>();
            int attempts = 0;
            while (targets.size() < degree && attempts < degree * 4) {
                int t = split + random.nextInt(n - split);
                if (targets.add(t)) {
                    addEdge(graph, a, vertices.get(t), request);
                }
                attempts++;
            }
        }
    }

    /**
     * Build a spanning tree (used for connected RANDOM graphs).
     */
    private void generateSpanningTree(Graph graph, GraphGenerationRequest request) {
        List<Vertex> vertices = graph.getVertices();
        int n = vertices.size();
        Set<Vertex> connected = new HashSet<>();
        connected.add(vertices.get(0));
        while (connected.size() < n) {
            Vertex from = getRandomElement(new ArrayList<>(connected));
            Vertex to = null;
            for (Vertex v : vertices) {
                if (!connected.contains(v)) {
                    to = v;
                    break;
                }
            }
            if (to != null) {
                addEdge(graph, from, to, request);
                connected.add(to);
            }
        }
    }

    /**
     * Add an edge to the graph.
     */
    private void addEdge(Graph graph, Vertex from, Vertex to, GraphGenerationRequest request) {
        double weight = 1.0;
        if (request.isWeighted()) {
            weight = request.getMinWeight() +
                    random.nextDouble() * (request.getMaxWeight() - request.getMinWeight());
            weight = Math.round(weight * 100.0) / 100.0;
        }

        Edge edge = Edge.builder()
                .graph(graph)
                .source(from)
                .target(to)
                .weight(weight)
                .build();

        graph.getEdges().add(edge);
    }

    /**
     * Check if edge already exists.
     */
    private boolean edgeExists(Graph graph, Vertex from, Vertex to) {
        for (Edge edge : graph.getEdges()) {
            boolean sameDirection = edge.getSource().equals(from) && edge.getTarget().equals(to);
            boolean reverseDirection = graph.getType() == GraphType.UNDIRECTED &&
                    edge.getSource().equals(to) && edge.getTarget().equals(from);
            if (sameDirection || reverseDirection) {
                return true;
            }
        }
        return false;
    }

    /**
     * Get random element from list.
     */
    private <T> T getRandomElement(List<T> list) {
        return list.get(random.nextInt(list.size()));
    }
}
