package com.graphapp.service.algorithm.comparison;

import com.graphapp.dto.ComparisonCandidate;
import com.graphapp.dto.ComparisonRequest;
import com.graphapp.model.Graph;
import com.graphapp.repository.GraphRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ComparisonRequestValidator {

    private final GraphRepository graphRepository;

    private static final int MAX_ALGORITHMS = 6;
    private static final long MAX_TOTAL_TIMEOUT_SECONDS = 120;
    private static final long BUILTIN_TIMEOUT_SECONDS = 60;
    private static final long SANDBOX_TIMEOUT_SECONDS = 30;

    public ValidationResult validate(ComparisonRequest req, List<ComparisonCandidate> candidates) {
        // 1. At least 2 selected
        int total = (req.getSlugs() != null ? req.getSlugs().size() : 0)
                  + (req.getAlgorithmIds() != null ? req.getAlgorithmIds().size() : 0);
        if (total < 2) {
            return new ValidationResult(false, "At least 2 algorithms must be selected", 400);
        }

        // 2. Count cap
        if (total > MAX_ALGORITHMS) {
            return new ValidationResult(false, "Max " + MAX_ALGORITHMS + " algorithms per comparison", 400);
        }

        // 3. Same category
        String category = req.getCategory();
        for (ComparisonCandidate c : candidates) {
            if (!category.equals(c.getCategory())) {
                return new ValidationResult(false,
                        "All algorithms must share category " + category, 400);
            }
        }

        // 4. Total timeout fail-fast
        long totalTimeout = candidates.stream()
                .mapToLong(c -> "BUILTIN".equals(c.getSource())
                        ? BUILTIN_TIMEOUT_SECONDS : SANDBOX_TIMEOUT_SECONDS)
                .sum();
        if (totalTimeout > MAX_TOTAL_TIMEOUT_SECONDS) {
            return new ValidationResult(false,
                    "Projected worst-case " + totalTimeout + "s > " + MAX_TOTAL_TIMEOUT_SECONDS + "s limit; remove "
                            + (candidates.size() - (int)(MAX_TOTAL_TIMEOUT_SECONDS / SANDBOX_TIMEOUT_SECONDS))
                            + " contributed algorithm(s)",
                    400);
        }

        // 5. Graph existence + type compatibility
        var graphOpt = graphRepository.findById(req.getGraphId());
        if (graphOpt.isEmpty()) {
            return new ValidationResult(false, "Graph not found", 404);
        }
        String graphType = graphOpt.get().getType().name();
        for (ComparisonCandidate c : candidates) {
            if (c.getSupportedGraphTypes() != null
                    && !c.getSupportedGraphTypes().contains(graphType)) {
                return new ValidationResult(false,
                        "Algorithm " + c.getName() + " does not support " + graphType + " graphs",
                        400);
            }
        }

        return new ValidationResult(true, null, 200);
    }

    public record ValidationResult(boolean ok, String error, int httpStatus) {}
}