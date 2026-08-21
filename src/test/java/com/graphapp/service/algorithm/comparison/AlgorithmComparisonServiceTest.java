package com.graphapp.service.algorithm.comparison;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.ComparisonRequest;
import com.graphapp.dto.ComparisonResult;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.service.BuiltinAlgorithmRegistry;
import com.graphapp.service.execution.AlgorithmExecutionDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlgorithmComparisonServiceTest {

    @Mock private BuiltinAlgorithmRegistry registry;
    @Mock private AlgorithmDefinitionRepository defRepo;
    @Mock private AlgorithmExecutionDispatcher dispatcher;
    @Mock private ComparisonRequestValidator validator;

    // ponytail: real extractor - pure stateless mapper; mocking it would re-implement it in the test
    private final ComparisonMetricExtractor extractor = new ComparisonMetricExtractor();

    private AlgorithmComparisonService service;

    @BeforeEach
    void setUp() {
        service = new AlgorithmComparisonService(registry, defRepo, dispatcher, validator, extractor);
    }

    private Map<String, Object> builtinEntry(String slug, String name) {
        return Map.of(
                "slug", slug,
                "name", name,
                "category", "MINIMUM_SPANNING_TREE",
                "timeComplexity", "O(E log E)",
                "spaceComplexity", "O(V)",
                "source", "BUILTIN");
    }

    private AlgorithmDefinition contributed(long id, String name) {
        AlgorithmDefinition def = new AlgorithmDefinition();
        def.setId(id);
        def.setName(name);
        def.setSource(AlgorithmSource.CONTRIBUTED);
        def.setCategory("SHORTEST_PATH");
        def.setTimeComplexity("O(V)");
        def.setSpaceComplexity("O(1)");
        def.setSupportedGraphTypes(List.of("UNDIRECTED", "DIRECTED"));
        return def;
    }

    @Test
    void happyPathTwoMstBuiltins() {
        when(registry.getBuiltins()).thenReturn(List.of(
                builtinEntry("kruskal", "Kruskal MST"),
                builtinEntry("prim", "Prim MST")));
        when(validator.validate(any(), any())).thenReturn(new ComparisonRequestValidator.ValidationResult(true, null, 200));
        when(dispatcher.execute(any())).thenReturn(
                AlgorithmResult.builder().algorithmName("Kruskal MST").success(true).executionTimeMs(10L).build(),
                AlgorithmResult.builder().algorithmName("Prim MST").success(true).executionTimeMs(20L).build());

        ComparisonRequest req = ComparisonRequest.builder()
                .graphId(1L)
                .category("MINIMUM_SPANNING_TREE")
                .slugs(List.of("kruskal", "prim"))
                .build();

        ComparisonResult result = service.compare(req);

        assertEquals(2, result.getEntries().size());
        assertEquals(2, result.getResults().size());
        assertEquals("SUCCESS", result.getEntries().get(0).getStatus());
        assertEquals("SUCCESS", result.getEntries().get(1).getStatus());
        assertEquals("Kruskal MST", result.getSummary().get("fastestAlgorithm"));
        assertEquals(10L, ((Number) result.getSummary().get("fastestTime")).longValue());
        assertEquals(2, ((Number) result.getSummary().get("successfulRuns")).longValue());
        assertNotNull(result.getRecommendation());
        assertTrue(result.getRecommendation().contains("Kruskal MST"));
    }

    @Test
    void errorIsolationOneContributedFailsOthersSucceed() {
        when(defRepo.findByStatus(ApprovalStatus.APPROVED)).thenReturn(List.of(
                contributed(1L, "Algo A"),
                contributed(2L, "Algo B")));
        when(validator.validate(any(), any())).thenReturn(new ComparisonRequestValidator.ValidationResult(true, null, 200));
        when(dispatcher.execute(any())).thenReturn(
                AlgorithmResult.builder().algorithmName("Algo A").success(true).executionTimeMs(5L).build(),
                AlgorithmResult.builder().algorithmName("Algo B").success(false).errorMessage("sandbox crashed").executionTimeMs(0L).build());

        ComparisonRequest req = ComparisonRequest.builder()
                .graphId(1L)
                .category("SHORTEST_PATH")
                .algorithmIds(List.of(1L, 2L))
                .build();

        ComparisonResult result = service.compare(req);

        assertEquals(2, result.getEntries().size());
        assertEquals("SUCCESS", result.getEntries().get(0).getStatus());
        assertEquals("ERROR", result.getEntries().get(1).getStatus());
        assertEquals(1, ((Number) result.getSummary().get("successfulRuns")).longValue());
        assertEquals("Algo A", result.getSummary().get("fastestAlgorithm"));
    }

    @Test
    void failFastWhenProjectedTimeoutExceedsLimit() {
        when(validator.validate(any(), any())).thenReturn(new ComparisonRequestValidator.ValidationResult(
                false, "Projected worst-case 150s > 120s limit; remove 1 contributed algorithm(s)", 400));

        ComparisonRequest req = ComparisonRequest.builder()
                .graphId(1L)
                .category("SHORTEST_PATH")
                .algorithmIds(List.of(1L, 2L, 3L, 4L, 5L))
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.compare(req));
        assertEquals(400, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("120"));
        verify(dispatcher, never()).execute(any());
    }
}