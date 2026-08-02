package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultEdge;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class LouvainCommunityServiceImpl implements LouvainCommunityService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    @Override
    public AlgorithmResult detect(Long graphId) {
        try {
            com.graphapp.model.Graph graph = graphRepository.findById(graphId)
                    .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));
            Graph<String, DefaultEdge> g = converter.toSimpleGraph(graph);
            Map<String, Integer> communities = detectCommunities(g);

            List<Map<String, Object>> result = new ArrayList<>();
            for (Map.Entry<String, Integer> e : communities.entrySet()) {
                Map<String, Object> m = new HashMap<>();
                m.put("vertex", e.getKey());
                m.put("community", e.getValue());
                result.add(m);
            }

            Map<String, Object> stats = new HashMap<>();
            stats.put("communityCount", new HashSet<>(communities.values()).size());
            stats.put("vertexCount", communities.size());

            return AlgorithmResult.builder()
                    .algorithmName("Louvain Community Detection")
                    .executionTimeMs(0L)
                    .result(result)
                    .statistics(stats)
                    .success(true)
                    .source("BUILTIN")
                    .build();
        } catch (Exception e) {
            log.error("Error detecting communities for graph {}", graphId, e);
            return AlgorithmResult.builder()
                    .algorithmName("Louvain Community Detection")
                    .executionTimeMs(0L)
                    .success(false)
                    .errorMessage(e.getMessage())
                    .source("BUILTIN")
                    .build();
        }
    }

    Map<String, Integer> detectCommunities(Graph<String, DefaultEdge> g) {
        List<String> nodes = new ArrayList<>(g.vertexSet());
        Map<String, Integer> label = new HashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            label.put(nodes.get(i), i);
        }
        if (g.edgeSet().isEmpty()) {
            return label;
        }

        boolean changed = true;
        int iterations = 0;
        while (changed && iterations < 100) {
            changed = false;
            iterations++;
            for (String v : nodes) {
                Map<Integer, Integer> counts = new HashMap<>();
                for (DefaultEdge e : g.edgesOf(v)) {
                    int lu = label.get(JGraphTConverter.other(g, v, e));
                    counts.put(lu, counts.getOrDefault(lu, 0) + 1);
                }
                if (counts.isEmpty()) {
                    continue;
                }
                int best = label.get(v);
                int bestCount = -1;
                for (Map.Entry<Integer, Integer> en : counts.entrySet()) {
                    int c = en.getKey();
                    int cnt = en.getValue();
                    if (cnt > bestCount || (cnt == bestCount && c < best)) {
                        best = c;
                        bestCount = cnt;
                    }
                }
                if (best != label.get(v)) {
                    label.put(v, best);
                    changed = true;
                }
            }
        }
        return label;
    }

}
