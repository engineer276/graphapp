package com.graphapp.service.algorithm.comparison;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.BetterIs;
import lombok.experimental.UtilityClass;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Static registry mapping canonical category names to their quality-metric spec:
 * a display label, the good/bad sense of the value, and how to extract the
 * metric from an {@link AlgorithmResult}.
 */
@UtilityClass
public class QualityMetricDescriptor {

    public record QualityMetricSpec(String label, BetterIs betterIs,
                                    Function<AlgorithmResult, Double> extractor) {
    }

    private static final Map<String, QualityMetricSpec> SPECS = createSpecs();

    private static Map<String, QualityMetricSpec> createSpecs() {
        Map<String, QualityMetricSpec> map = new LinkedHashMap<>();
        map.put("SHORTEST_PATH", new QualityMetricSpec("Path Weight", BetterIs.LOWER,
                r -> r.getTotalWeight()));
        map.put("MINIMUM_SPANNING_TREE", new QualityMetricSpec("Total Weight", BetterIs.LOWER,
                r -> r.getTotalWeight()));
        map.put("TRAVERSAL", new QualityMetricSpec("Visited Vertices", BetterIs.HIGHER,
                r -> Double.valueOf(r.getStatistics() != null
                        && r.getStatistics().get("visitedCount") instanceof Number n ? n.doubleValue() : 0)));
        map.put("CENTRALITY", new QualityMetricSpec("Highest Score", BetterIs.HIGHER,
                r -> Double.valueOf(r.getStatistics() != null
                        && r.getStatistics().get("highestScore") instanceof Number n ? n.doubleValue() : 0)));
        map.put("CLIQUE", new QualityMetricSpec("Max Clique Size", BetterIs.HIGHER,
                r -> Double.valueOf(r.getStatistics() != null
                        && r.getStatistics().get("maxCliqueSize") instanceof Number n ? n.doubleValue() : 0)));
        map.put("GRAPH_COLORING", new QualityMetricSpec("Colors Used", BetterIs.LOWER,
                r -> {
                    Map<String, Object> s = r.getStatistics();
                    if (s == null) return 0.0;
                    if (s.get("colorCount") instanceof Number n) return n.doubleValue();
                    if (s.get("chromaticNumber") instanceof Number n2) return n2.doubleValue();
                    return 0.0;
                }));
        map.put("COMMUNITY_DETECTION", new QualityMetricSpec("Community Count", BetterIs.DESCRIPTIVE,
                r -> Double.valueOf(r.getStatistics() != null
                        && r.getStatistics().get("communityCount") instanceof Number n ? n.doubleValue() : 0)));
        map.put("CONSTRAINT_PROGRAMMING", new QualityMetricSpec("Solved", BetterIs.HIGHER,
                r -> {
                    Object res = r.getResult();
                    if (res instanceof Map<?, ?> m && Boolean.TRUE.equals(m.get("solved"))) return 1.0;
                    if (res instanceof com.fasterxml.jackson.databind.JsonNode jn
                            && jn.has("solved") && jn.get("solved").asBoolean()) return 1.0;
                    return 0.0;
                }));
        map.put("CONSTRAINED_CLUSTERING", new QualityMetricSpec("Cluster Count", BetterIs.DESCRIPTIVE,
                r -> Double.valueOf(r.getStatistics() != null
                        && r.getStatistics().get("clusterCount") instanceof Number n ? n.doubleValue() : 0)));
        return Collections.unmodifiableMap(map);
    }

    public static QualityMetricSpec forCategory(String category) {
        return SPECS.get(category);
    }

    public static Set<String> allCategories() {
        return SPECS.keySet();
    }
}