package com.graphapp.util;

import com.graphapp.model.Edge;
import com.graphapp.model.Vertex;
import jakarta.annotation.Nonnull;
import org.jgrapht.Graph;
import org.jgrapht.graph.*;
import org.springframework.stereotype.Component;

@Component
public class JGraphTConverter {

    /**
     * Convert domain Graph to JGraphT Graph
     */
    public Graph<String, DefaultWeightedEdge> toJGraphT(com.graphapp.model.Graph graph) {
        Graph<String, DefaultWeightedEdge> jgraph = getStringDefaultWeightedEdgeGraph(graph);

        // Add vertices
        for (Vertex vertex : graph.getVertices()) {
            jgraph.addVertex(vertex.getLabel());
        }

        // Add edges
        for (Edge edge : graph.getEdges()) {
            DefaultWeightedEdge e = jgraph.addEdge(
                    edge.getSource().getLabel(),
                    edge.getTarget().getLabel()
            );

            if (e != null && graph.isWeighted()) {
                jgraph.setEdgeWeight(e, edge.getWeight());
            }
        }

        return jgraph;
    }

    @Nonnull
    private static Graph<String, DefaultWeightedEdge> getStringDefaultWeightedEdgeGraph(com.graphapp.model.Graph graph) {
        Graph<String, DefaultWeightedEdge> jgraph;

        // Create appropriate graph type
        if (graph.getType() == com.graphapp.model.GraphType.DIRECTED) {
            if (graph.isWeighted()) {
                jgraph = new DefaultDirectedWeightedGraph<>(DefaultWeightedEdge.class);
            } else {
                jgraph = new DefaultDirectedGraph<>(DefaultWeightedEdge.class);
            }
        } else {
            if (graph.isWeighted()) {
                jgraph = new DefaultUndirectedWeightedGraph<>(DefaultWeightedEdge.class);
            } else {
                jgraph = new SimpleGraph<>(DefaultWeightedEdge.class);
            }
        }
        return jgraph;
    }

    /**
     * Convert to simple unweighted graph
     */
    public Graph<String, DefaultEdge> toSimpleGraph(com.graphapp.model.Graph graph) {
        Graph<String, DefaultEdge> jgraph;

        if (graph.getType() == com.graphapp.model.GraphType.DIRECTED) {
            jgraph = new DefaultDirectedGraph<>(DefaultEdge.class);
        } else {
            jgraph = new SimpleGraph<>(DefaultEdge.class);
        }

        // Add vertices
        for (Vertex vertex : graph.getVertices()) {
            jgraph.addVertex(vertex.getLabel());
        }

        // Add edges
        for (Edge edge : graph.getEdges()) {
            jgraph.addEdge(
                    edge.getSource().getLabel(),
                    edge.getTarget().getLabel()
            );
        }

        return jgraph;
    }

    /**
     * Check if graph is valid for conversion
     */
    public boolean isValid(com.graphapp.model.Graph graph) {
        if (graph == null || graph.getVertices().isEmpty()) {
            return false;
        }

        // Check if all edges reference valid vertices
        for (Edge edge : graph.getEdges()) {
            if (edge.getSource() == null || edge.getTarget() == null) {
                return false;
            }

            boolean sourceExists = graph.getVertices().stream()
                    .anyMatch(v -> v.getLabel().equals(edge.getSource().getLabel()));
            boolean targetExists = graph.getVertices().stream()
                    .anyMatch(v -> v.getLabel().equals(edge.getTarget().getLabel()));

            if (!sourceExists || !targetExists) {
                return false;
            }
        }

        return true;
    }

    public static <V, E> V other(Graph<V, E> g, V v, E e) {
        V target = g.getEdgeTarget(e);
        return target.equals(v) ? g.getEdgeSource(e) : target;
    }
}