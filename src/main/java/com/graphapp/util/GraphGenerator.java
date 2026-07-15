package com.graphapp.util;

import com.graphapp.dto.GraphGenerationRequest;
import com.graphapp.model.Edge;
import com.graphapp.model.Graph;
import com.graphapp.model.Vertex;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class GraphGenerator {

    private static final Random random = new Random();

    /**
     * Generate a random graph based on request parameters
     */
    public Graph generate(GraphGenerationRequest request) {
        Graph graph = Graph.builder()
                .name(request.getName())
                .type(request.getType())
                .weighted(request.isWeighted())
                .vertices(new ArrayList<>())
                .edges(new ArrayList<>())
                .build();

        // Generate vertices
        generateVertices(graph, request.getVertexCount());

        // Generate edges
        if (request.isConnected()) {
            generateConnectedEdges(graph, request);
        } else {
            generateRandomEdges(graph, request);
        }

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
     * Generate edges ensuring graph connectivity
     */
    private void generateConnectedEdges(Graph graph, GraphGenerationRequest request) {
        List<Vertex> vertices = graph.getVertices();
        int n = vertices.size();
        int targetEdges = Math.min(request.getEdgeCount(), n * (n - 1) / 2);

        // First, create a spanning tree to ensure connectivity
        Set<Vertex> connected = new HashSet<>();
        connected.add(vertices.get(0));

        while (connected.size() < n) {
            Vertex from = getRandomElement(new ArrayList<>(connected));
            Vertex to = null;

            // Find first unconnected vertex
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

        // Add remaining edges randomly
        int currentEdges = graph.getEdges().size();
        int attemptsLeft = targetEdges * 3;

        while (currentEdges < targetEdges && attemptsLeft > 0) {
            Vertex from = getRandomElement(vertices);
            Vertex to = getRandomElement(vertices);

            if (!from.equals(to) && edgeExists(graph, from, to)) {
                addEdge(graph, from, to, request);
                currentEdges++;
            }
            attemptsLeft--;
        }
    }

    /**
     * Generate random edges without ensuring connectivity
     */
    private void generateRandomEdges(Graph graph, GraphGenerationRequest request) {
        List<Vertex> vertices = graph.getVertices();
        int targetEdges = request.getEdgeCount();
        int attempts = targetEdges * 3;

        while (graph.getEdges().size() < targetEdges && attempts > 0) {
            Vertex from = getRandomElement(vertices);
            Vertex to = getRandomElement(vertices);

            if (!from.equals(to) && edgeExists(graph, from, to)) {
                addEdge(graph, from, to, request);
            }
            attempts--;
        }
    }

    /**
     * Add an edge to the graph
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
     * Check if edge already exists
     */
    private boolean edgeExists(Graph graph, Vertex from, Vertex to) {
        for (Edge edge : graph.getEdges()) {
            boolean sameDirection = edge.getSource().equals(from) && edge.getTarget().equals(to);

            // Check reverse direction only for undirected graphs
            boolean reverseDirection = graph.getType() == com.graphapp.model.GraphType.UNDIRECTED &&
                    edge.getSource().equals(to) && edge.getTarget().equals(from);

            if (sameDirection || reverseDirection) {
                return false;
            }
        }
        return true;
    }

    /**
     * Get random element from list
     */
    private <T> T getRandomElement(List<T> list) {
        return list.get(random.nextInt(list.size()));
    }
}