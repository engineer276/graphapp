package com.graphapp.service.algorithm.comparison;

import com.graphapp.dto.AlgorithmExecuteRequest;
import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.ComparisonCandidate;
import com.graphapp.dto.ComparisonEntry;
import com.graphapp.dto.ComparisonRequest;
import com.graphapp.dto.ComparisonResult;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.service.BuiltinAlgorithmRegistry;
import com.graphapp.service.execution.AlgorithmExecutionDispatcher;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs a set of same-category algorithms (builtin + APPROVED contributed) on one
 * graph and aggregates per-algorithm metrics into a {@link ComparisonResult}.
 * <p>
 * Fail-fast: the {@link ComparisonRequestValidator} rejects wrong-category / &lt;2 /
 * count-cap / projected-total-timeout / graph-incompat requests BEFORE any
 * algorithm executes. Per-algorithm failures are isolated: one failing run never
 * aborts the others (the dispatcher already try/catches; executeSafe is belt-and-suspenders).
 */
@Service
@RequiredArgsConstructor
public class AlgorithmComparisonService {

    private final BuiltinAlgorithmRegistry registry;
    private final AlgorithmDefinitionRepository defRepo;
    private final AlgorithmExecutionDispatcher dispatcher;
    private final ComparisonRequestValidator validator;
    private final ComparisonMetricExtractor extractor;

    public ComparisonResult compare(ComparisonRequest req) {
        List<ComparisonCandidate> candidates = buildCandidates(req);

        ComparisonRequestValidator.ValidationResult vr = validator.validate(req, candidates);
        if (!vr.ok()) {
            throw new ResponseStatusException(HttpStatus.valueOf(vr.httpStatus()), vr.error());
        }

        List<ComparisonEntry> entries = new ArrayList<>();
        List<AlgorithmResult> rawResults = new ArrayList<>();
        for (ComparisonCandidate c : candidates) {
            AlgorithmResult result = executeSafe(c, req);
            rawResults.add(result);
            entries.add(extractor.toEntry(result, c));
        }

        return buildResult(entries, rawResults, req.getCategory());
    }

    private List<ComparisonCandidate> buildCandidates(ComparisonRequest req) {
        List<ComparisonCandidate> candidates = new ArrayList<>();

        if (req.getSlugs() != null && !req.getSlugs().isEmpty()) {
            registry.getBuiltins().stream()
                    .filter(m -> req.getCategory().equals(m.get("category")))
                    .filter(m -> req.getSlugs().contains(m.get("slug")))
                    .forEach(m -> candidates.add(ComparisonCandidate.builder()
                            .slug((String) m.get("slug"))
                            .name((String) m.get("name"))
                            .source("BUILTIN")
                            .category((String) m.get("category"))
                            .timeComplexity((String) m.get("timeComplexity"))
                            .spaceComplexity((String) m.get("spaceComplexity"))
                            // ponytail: registry entries carry no supportedGraphTypes key;
                            // builtins run on both graph types (services handle either)
                            .supportedGraphTypes(List.of("UNDIRECTED", "DIRECTED"))
                            .build()));
        }

        if (req.getAlgorithmIds() != null && !req.getAlgorithmIds().isEmpty()) {
            List<AlgorithmDefinition> approved = defRepo.findByStatus(ApprovalStatus.APPROVED);
            for (AlgorithmDefinition def : approved) {
                if (AlgorithmSource.CONTRIBUTED.equals(def.getSource())
                        && req.getCategory().equals(def.getCategory())
                        && req.getAlgorithmIds().contains(def.getId())) {
                    candidates.add(ComparisonCandidate.builder()
                            .algorithmId(def.getId())
                            .name(def.getName())
                            .source("CONTRIBUTED")
                            .category(def.getCategory())
                            .timeComplexity(def.getTimeComplexity())
                            .spaceComplexity(def.getSpaceComplexity())
                            .supportedGraphTypes(def.getSupportedGraphTypes())
                            .build());
                }
            }
        }

        return candidates;
    }

    private AlgorithmResult executeSafe(ComparisonCandidate c, ComparisonRequest req) {
        try {
            AlgorithmExecuteRequest execReq = AlgorithmExecuteRequest.builder()
                    .graphId(req.getGraphId())
                    .slug(c.getSlug())
                    .algorithmId(c.getAlgorithmId())
                    .sourceVertex(req.getSourceVertex())
                    .targetVertex(req.getTargetVertex())
                    .parameters(req.getParameters())
                    .build();
            return dispatcher.execute(execReq);
        } catch (Exception e) {
            return AlgorithmResult.builder()
                    .algorithmName(c.getName())
                    .success(false)
                    .errorMessage(e.getMessage())
                    .executionTimeMs(0L)
                    .build();
        }
    }

    private ComparisonResult buildResult(List<ComparisonEntry> entries, List<AlgorithmResult> results, String category) {
        ComparisonEntry fastest = entries.stream()
                .filter(e -> "SUCCESS".equals(e.getStatus()))
                .min(Comparator.comparingLong(ComparisonEntry::getExecutionTimeMs))
                .orElse(null);

        double avgTime = entries.stream()
                .filter(e -> "SUCCESS".equals(e.getStatus()))
                .mapToLong(ComparisonEntry::getExecutionTimeMs)
                .average()
                .orElse(0.0);

        long successfulRuns = entries.stream()
                .filter(e -> "SUCCESS".equals(e.getStatus()))
                .count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("category", category);
        summary.put("totalAlgorithms", entries.size());
        summary.put("successfulRuns", successfulRuns);
        summary.put("fastestAlgorithm", fastest != null ? fastest.getAlgorithmName() : "N/A");
        summary.put("fastestTime", fastest != null ? fastest.getExecutionTimeMs() : 0);
        summary.put("averageExecutionTime", avgTime);

        String recommendation = fastest != null
                ? String.format("For this graph, %s performed best with %d ms execution time",
                        fastest.getAlgorithmName(), fastest.getExecutionTimeMs())
                : "No successful algorithm execution";

        return ComparisonResult.builder()
                .results(results)
                .entries(entries)
                .summary(summary)
                .recommendation(recommendation)
                .build();
    }
}