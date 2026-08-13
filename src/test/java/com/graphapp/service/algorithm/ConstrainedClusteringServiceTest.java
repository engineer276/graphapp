package com.graphapp.service.algorithm;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConstrainedClusteringServiceTest {

    private Map<String, String> cluster(List<String> vertices, List<String> mustLink, List<String> cannotLink) {
        return new ConstrainedClusteringService(null).clusterAssignments(vertices, mustLink, cannotLink);
    }

    @Test
    void noConstraintsChainMergesIntoOneCluster() {
        // A-B-C chain: all edges are must-link, no cannot-link → one cluster
        List<String> vertices = List.of("A", "B", "C");
        List<String> mustLink = List.of("A,B", "B,C");
        List<String> cannotLink = List.of();

        Map<String, String> result = cluster(vertices, mustLink, cannotLink);

        // All should share the same root
        assertEquals(result.get("A"), result.get("B"));
        assertEquals(result.get("B"), result.get("C"));
    }

    @Test
    void mustLinkAndCannotLinkSeparatesGraph() {
        // Vertices A-E, edges A-B, B-C, D-E
        // mustLink ["A,B"], cannotLink ["A,D"]
        // Expected: {A,B,C} one cluster, {D,E} one cluster → 2 clusters
        List<String> vertices = List.of("A", "B", "C", "D", "E");
        List<String> mustLink = List.of("A,B", "B,C", "D,E");
        List<String> cannotLink = List.of("A,D");

        Map<String, String> result = cluster(vertices, mustLink, cannotLink);

        assertEquals(result.get("A"), result.get("B"));
        assertEquals(result.get("B"), result.get("C"));
        assertEquals(result.get("D"), result.get("E"));
        assertNotEquals(result.get("A"), result.get("D"));

        long clusterCount = result.values().stream().distinct().count();
        assertEquals(2, clusterCount);
    }

    @Test
    void cannotLinkPreventsEdgeUnion() {
        // Edge A-B + cannotLink "A,B" → 2 clusters
        List<String> vertices = List.of("A", "B");
        List<String> mustLink = List.of("A,B");
        List<String> cannotLink = List.of("A,B");

        Map<String, String> result = cluster(vertices, mustLink, cannotLink);

        assertNotEquals(result.get("A"), result.get("B"));
        assertEquals(2, result.values().stream().distinct().count());
    }

    @Test
    void unknownLabelsInConstraintsSilentlyIgnored() {
        List<String> vertices = List.of("A", "B");
        List<String> mustLink = List.of("A,B", "X,Y");  // X,Y not in vertices
        List<String> cannotLink = List.of("A,Z");         // Z not in vertices

        Map<String, String> result = cluster(vertices, mustLink, cannotLink);

        assertEquals(result.get("A"), result.get("B"));
        assertEquals(1, result.values().stream().distinct().count());
    }

    @Test
    void stepsAreRecordedWhenProvided() {
        List<String> vertices = List.of("A", "B", "C");
        List<String> mustLink = List.of("A,B");
        List<String> cannotLink = List.of("B,C");

        List<com.graphapp.dto.AlgorithmStep> steps = new ArrayList<>();
        new ConstrainedClusteringService(null).clusterAssignments(vertices, mustLink, cannotLink, steps);

        assertFalse(steps.isEmpty());
        assertEquals("INIT", steps.get(0).getType());
        assertEquals("END", steps.get(steps.size() - 1).getType());
    }

    @Test
    void cannotLinkBothDirectionsChecked() {
        // mustLink "A,B" but cannotLink "B,A" (reverse) → should block union
        List<String> vertices = List.of("A", "B");
        List<String> mustLink = List.of("A,B");
        List<String> cannotLink = List.of("B,A");

        Map<String, String> result = cluster(vertices, mustLink, cannotLink);

        assertNotEquals(result.get("A"), result.get("B"));
    }
}
