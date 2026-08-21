package com.graphapp.service.algorithm.comparison;

import com.graphapp.dto.ComparisonCandidate;
import com.graphapp.dto.ComparisonRequest;
import com.graphapp.model.Graph;
import com.graphapp.model.GraphType;
import com.graphapp.repository.GraphRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComparisonRequestValidatorTest {

    @Mock private GraphRepository graphRepository;
    private ComparisonRequestValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ComparisonRequestValidator(graphRepository);
    }

    private ComparisonCandidate builtin(String slug, String category) {
        return ComparisonCandidate.builder()
                .slug(slug).name(slug + " Name").source("BUILTIN")
                .category(category).timeComplexity("O(V+E)").spaceComplexity("O(V)")
                .supportedGraphTypes(List.of("UNDIRECTED", "DIRECTED"))
                .build();
    }

    private ComparisonCandidate contributed(long id, String category) {
        return ComparisonCandidate.builder()
                .algorithmId(id).name("Contributed " + id).source("CONTRIBUTED")
                .category(category).timeComplexity("O(V)").spaceComplexity("O(1)")
                .supportedGraphTypes(List.of("UNDIRECTED"))
                .build();
    }

    @Test
    void happyPassTwoBuiltinsSameCategory() {
        Graph g = new Graph();
        g.setType(GraphType.UNDIRECTED);
        lenient().when(graphRepository.findById(1L)).thenReturn(Optional.of(g));

        ComparisonRequest req = ComparisonRequest.builder()
                .graphId(1L).category("SHORTEST_PATH")
                .slugs(List.of("dijkstra", "bellman-ford"))
                .build();
        List<ComparisonCandidate> candidates = List.of(
                builtin("dijkstra", "SHORTEST_PATH"),
                builtin("bellman-ford", "SHORTEST_PATH"));

        var result = validator.validate(req, candidates);
        assertTrue(result.ok());
        assertNull(result.error());
    }

    @Test
    void failOnMixedCategory() {
        Graph g = new Graph();
        g.setType(GraphType.UNDIRECTED);
        lenient().when(graphRepository.findById(1L)).thenReturn(Optional.of(g));

        ComparisonRequest req = ComparisonRequest.builder()
                .graphId(1L).category("SHORTEST_PATH")
                .slugs(List.of("dijkstra", "kruskal"))
                .build();
        List<ComparisonCandidate> candidates = List.of(
                builtin("dijkstra", "SHORTEST_PATH"),
                builtin("kruskal", "MINIMUM_SPANNING_TREE"));

        var result = validator.validate(req, candidates);
        assertFalse(result.ok());
        assertEquals(400, result.httpStatus());
        assertTrue(result.error().toLowerCase().contains("category"));
    }

    @Test
    void failOnCountCapExceeded() {
        Graph g = new Graph();
        g.setType(GraphType.UNDIRECTED);
        lenient().when(graphRepository.findById(1L)).thenReturn(Optional.of(g));

        ComparisonRequest req = ComparisonRequest.builder()
                .graphId(1L).category("SHORTEST_PATH")
                .algorithmIds(List.of(1L,2L,3L,4L,5L,6L,7L))
                .build();
        List<ComparisonCandidate> candidates = List.of(
                contributed(1,"SHORTEST_PATH"), contributed(2,"SHORTEST_PATH"),
                contributed(3,"SHORTEST_PATH"), contributed(4,"SHORTEST_PATH"),
                contributed(5,"SHORTEST_PATH"), contributed(6,"SHORTEST_PATH"),
                contributed(7,"SHORTEST_PATH"));

        var result = validator.validate(req, candidates);
        assertFalse(result.ok());
        assertEquals(400, result.httpStatus());
        assertTrue(result.error().toLowerCase().contains("max") || result.error().contains("6"));
    }

    @Test
    void failOnTotalTimeoutExceeded() {
        Graph g = new Graph();
        g.setType(GraphType.UNDIRECTED);
        lenient().when(graphRepository.findById(1L)).thenReturn(Optional.of(g));

        ComparisonRequest req = ComparisonRequest.builder()
                .graphId(1L).category("SHORTEST_PATH")
                .algorithmIds(List.of(1L,2L,3L,4L,5L))
                .build();
        List<ComparisonCandidate> candidates = List.of(
                contributed(1,"SHORTEST_PATH"), contributed(2,"SHORTEST_PATH"),
                contributed(3,"SHORTEST_PATH"), contributed(4,"SHORTEST_PATH"),
                contributed(5,"SHORTEST_PATH"));
        // 5 contributed × 30s sandbox = 150s > 120s limit

        var result = validator.validate(req, candidates);
        assertFalse(result.ok());
        assertEquals(400, result.httpStatus());
        assertTrue(result.error().contains("120") || result.error().toLowerCase().contains("timeout"));
    }
}