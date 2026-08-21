package com.graphapp.service.algorithm.comparison;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.BetterIs;
import com.graphapp.service.algorithm.comparison.QualityMetricDescriptor.QualityMetricSpec;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QualityMetricDescriptorTest {

    @Test
    void allCategoriesContainsAllNineCategories() {
        assertEquals(9, QualityMetricDescriptor.allCategories().size());
        assertTrue(QualityMetricDescriptor.allCategories().contains("SHORTEST_PATH"));
        assertTrue(QualityMetricDescriptor.allCategories().contains("MINIMUM_SPANNING_TREE"));
        assertTrue(QualityMetricDescriptor.allCategories().contains("TRAVERSAL"));
        assertTrue(QualityMetricDescriptor.allCategories().contains("CENTRALITY"));
        assertTrue(QualityMetricDescriptor.allCategories().contains("CLIQUE"));
        assertTrue(QualityMetricDescriptor.allCategories().contains("GRAPH_COLORING"));
        assertTrue(QualityMetricDescriptor.allCategories().contains("COMMUNITY_DETECTION"));
        assertTrue(QualityMetricDescriptor.allCategories().contains("CONSTRAINT_PROGRAMMING"));
        assertTrue(QualityMetricDescriptor.allCategories().contains("CONSTRAINED_CLUSTERING"));
    }

    @Test
    void communityDetectionIsDescriptive() {
        assertEquals(BetterIs.DESCRIPTIVE, QualityMetricDescriptor.forCategory("COMMUNITY_DETECTION").betterIs());
    }

    @Test
    void shortestPathIsLower() {
        assertEquals(BetterIs.LOWER, QualityMetricDescriptor.forCategory("SHORTEST_PATH").betterIs());
    }

    @Test
    void graphColoringLabel() {
        assertEquals("Colors Used", QualityMetricDescriptor.forCategory("GRAPH_COLORING").label());
    }

    @Test
    void traversalExtractorReadsVisitedCount() {
        AlgorithmResult r = AlgorithmResult.builder().statistics(Map.of("visitedCount", 5)).build();
        QualityMetricSpec spec = QualityMetricDescriptor.forCategory("TRAVERSAL");
        assertEquals(5.0, spec.extractor().apply(r));
    }

    @Test
    void constraintProgrammingExtractorReadsSolvedFlag() {
        AlgorithmResult r = AlgorithmResult.builder().result(Map.of("solved", true)).build();
        QualityMetricSpec spec = QualityMetricDescriptor.forCategory("CONSTRAINT_PROGRAMMING");
        assertEquals(1.0, spec.extractor().apply(r));
    }
}