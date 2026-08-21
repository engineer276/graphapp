package com.graphapp.service.algorithm.comparison;

import com.graphapp.dto.*;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ComparisonMetricExtractor {

    public ComparisonEntry toEntry(AlgorithmResult r, ComparisonCandidate candidate) {
        QualityMetricDescriptor.QualityMetricSpec spec =
                QualityMetricDescriptor.forCategory(candidate.getCategory());

        return ComparisonEntry.builder()
                .algorithmName(candidate.getName())
                .source(candidate.getSource())
                .category(candidate.getCategory())
                .timeComplexity(candidate.getTimeComplexity())
                .spaceComplexity(candidate.getSpaceComplexity())
                .executionTimeMs(r.getExecutionTimeMs())
                .stepCount(normalizeStepCount(r))
                .qualityMetric(spec != null ? spec.extractor().apply(r) : null)
                .qualityMetricLabel(spec != null ? spec.label() : null)
                .betterIs(spec != null ? spec.betterIs() : null)
                .status(normalizeStatus(r))
                .errorMessage(r.getErrorMessage())
                .result(r.getResult())
                .build();
    }

    private int normalizeStepCount(AlgorithmResult r) {
        // 1. Explicit steps list
        if (r.getSteps() != null) {
            return r.getSteps().size();
        }
        // 2. result is a List (CPSolver/MaxClique stash steps/clique in result)
        if (r.getResult() instanceof List<?> l) {
            return l.size();
        }
        // 3. result is a Map with a "steps" key
        if (r.getResult() instanceof Map<?, ?> m && m.get("steps") instanceof List<?> s) {
            return s.size();
        }
        return 0;
    }

    private String normalizeStatus(AlgorithmResult r) {
        if (r.isSuccess()) {
            return "SUCCESS";
        }
        String msg = r.getErrorMessage() != null ? r.getErrorMessage().toLowerCase() : "";
        if (msg.contains("timeout") || msg.contains("timed out")) {
            return "TIMEOUT";
        }
        return "ERROR";
    }
}