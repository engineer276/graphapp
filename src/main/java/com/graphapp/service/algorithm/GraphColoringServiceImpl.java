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
public class GraphColoringServiceImpl implements GraphColoringService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    @Override
    public AlgorithmResult color(Long graphId) {
        try {
            com.graphapp.model.Graph graph = graphRepository.findById(graphId)
                    .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));
            Graph<String, DefaultEdge> g = converter.toSimpleGraph(graph);
            Map<String, Integer> coloring = colorGraph(g);

            List<Map<String, Object>> result = new ArrayList<>();
            for (Map.Entry<String, Integer> e : coloring.entrySet()) {
                Map<String, Object> m = new HashMap<>();
                m.put("vertex", e.getKey());
                m.put("color", e.getValue());
                result.add(m);
            }

            Map<String, Object> stats = new HashMap<>();
            stats.put("colorCount", new HashSet<>(coloring.values()).size());
            stats.put("vertexCount", coloring.size());

            return AlgorithmResult.builder()
                    .algorithmName("Bounded-Degree Graph Coloring")
                    .executionTimeMs(0L)
                    .result(result)
                    .statistics(stats)
                    .success(true)
                    .source("BUILTIN")
                    .build();
        } catch (Exception e) {
            log.error("Error coloring graph {}", graphId, e);
            return AlgorithmResult.builder()
                    .algorithmName("Bounded-Degree Graph Coloring")
                    .executionTimeMs(0L)
                    .success(false)
                    .errorMessage(e.getMessage())
                    .source("BUILTIN")
                    .build();
        }
    }

    Map<String, Integer> colorGraph(Graph<String, DefaultEdge> g) {
        Map<String, Integer> color = new HashMap<>();
        List<String> order = new ArrayList<>(g.vertexSet());
        order.sort((a, b) -> Integer.compare(g.degreeOf(b), g.degreeOf(a)));

        for (String v : order) {
            Set<Integer> used = new HashSet<>();
            for (DefaultEdge e : g.edgesOf(v)) {
                Integer c = color.get(JGraphTConverter.other(g, v, e));
                if (c != null) {
                    used.add(c);
                }
            }
            int c = 0;
            while (used.contains(c)) {
                c++;
            }
            color.put(v, c);
        }
        return color;
    }

}
