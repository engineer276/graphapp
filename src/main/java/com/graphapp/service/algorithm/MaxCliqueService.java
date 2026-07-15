package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.Graph;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.alg.clique.BronKerboschCliqueFinder;
import org.jgrapht.graph.DefaultEdge;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MaxCliqueService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    /**
     * Find maximum clique using Bron-Kerbosch algorithm
     */
    public AlgorithmResult findMaxClique(Long graphId) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultEdge> jgraph = converter.toSimpleGraph(graph);

            long startTime = System.currentTimeMillis();

            BronKerboschCliqueFinder<String, DefaultEdge> cliqueFinder =
                    new BronKerboschCliqueFinder<>(jgraph);

            // Find all maximal cliques
            Iterator<Set<String>> iterator = cliqueFinder.iterator();

            Set<String> maxClique = new HashSet<>();
            List<Set<String>> allMaximalCliques = new ArrayList<>();

            while (iterator.hasNext()) {
                Set<String> clique = iterator.next();
                allMaximalCliques.add(new HashSet<>(clique));

                if (clique.size() > maxClique.size()) {
                    maxClique = clique;
                }
            }

            long executionTime = System.currentTimeMillis() - startTime;

            List<String> maxCliqueList = new ArrayList<>(maxClique);
            Collections.sort(maxCliqueList);

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("maxCliqueSize", maxClique.size());
            statistics.put("maxClique", maxCliqueList);
            statistics.put("totalMaximalCliques", allMaximalCliques.size());
            statistics.put("graphVertices", graph.getVertexCount());
            statistics.put("graphEdges", graph.getEdgeCount());

            // Add top 5 largest cliques - FIX: Convert Sets to Lists
            List<List<String>> topCliquesInfo = allMaximalCliques.stream()
                    .sorted((a, b) -> Integer.compare(b.size(), a.size()))
                    .limit(5)
                    .map(clique -> {
                        List<String> cliqueList = new ArrayList<>(clique);
                        Collections.sort(cliqueList);
                        return cliqueList;
                    })
                    .collect(Collectors.toList());

            statistics.put("top5Cliques", topCliquesInfo);

            return AlgorithmResult.builder()
                    .algorithmName("Bron-Kerbosch Max Clique")
                    .executionTimeMs(executionTime)
                    .result(maxCliqueList)  // This is correct - List<String>
                    .statistics(statistics)
                    .success(true)
                    .build();

        } catch (Exception e) {
            log.error("Error executing Max Clique algorithm", e);
            return buildErrorResult("Bron-Kerbosch Max Clique", e.getMessage());
        }
    }

    /**
     * Find all maximal cliques
     */
    public AlgorithmResult findAllMaximalCliques(Long graphId) {
        try {
            Graph graph = getGraph(graphId);
            org.jgrapht.Graph<String, DefaultEdge> jgraph = converter.toSimpleGraph(graph);

            long startTime = System.currentTimeMillis();

            BronKerboschCliqueFinder<String, DefaultEdge> cliqueFinder =
                    new BronKerboschCliqueFinder<>(jgraph);

            List<Set<String>> allMaximalCliques = new ArrayList<>();

            for (Set<String> strings : cliqueFinder) {
                allMaximalCliques.add(new HashSet<>(strings));
            }

            long executionTime = System.currentTimeMillis() - startTime;

            // Sort by size
            allMaximalCliques.sort((a, b) -> Integer.compare(b.size(), a.size()));

            // FIX: Convert all Sets to Lists for proper serialization
            List<List<String>> cliquesAsList = allMaximalCliques.stream()
                    .map(clique -> {
                        List<String> cliqueList = new ArrayList<>(clique);
                        Collections.sort(cliqueList);
                        return cliqueList;
                    })
                    .collect(Collectors.toList());

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("totalMaximalCliques", allMaximalCliques.size());
            statistics.put("largestCliqueSize", allMaximalCliques.isEmpty() ? 0 : allMaximalCliques.get(0).size());
            statistics.put("smallestCliqueSize", allMaximalCliques.isEmpty() ? 0 :
                    allMaximalCliques.get(allMaximalCliques.size() - 1).size());

            // Size distribution
            Map<Integer, Long> sizeDistribution = allMaximalCliques.stream()
                    .collect(Collectors.groupingBy(Set::size, Collectors.counting()));
            statistics.put("sizeDistribution", sizeDistribution);

            return AlgorithmResult.builder()
                    .algorithmName("All Maximal Cliques")
                    .executionTimeMs(executionTime)
                    .result(cliquesAsList)  // FIX: Use List<List<String>> instead of List<Set<String>>
                    .statistics(statistics)
                    .success(true)
                    .build();

        } catch (Exception e) {
            log.error("Error finding all maximal cliques", e);
            return buildErrorResult("All Maximal Cliques", e.getMessage());
        }
    }

    private Graph getGraph(Long graphId) {
        return graphRepository.findById(graphId)
                .orElseThrow(() -> new RuntimeException("Graph not found with id: " + graphId));
    }

    private AlgorithmResult buildErrorResult(String algorithmName, String errorMessage) {
        return AlgorithmResult.builder()
                .algorithmName(algorithmName)
                .executionTimeMs(0L)
                .success(false)
                .errorMessage(errorMessage)
                .build();
    }
}