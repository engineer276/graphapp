package com.graphapp.service.execution;

import com.graphapp.dto.AlgorithmExecuteRequest;
import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.repository.GraphRepository;
import com.graphapp.service.algorithm.GraphColoringService;
import com.graphapp.service.algorithm.LouvainCommunityService;
import com.graphapp.service.algorithm.MaxCliqueService;
import com.graphapp.service.algorithm.MSTService;
import com.graphapp.service.algorithm.PageRankService;
import com.graphapp.service.algorithm.ShortestPathService;
import com.graphapp.service.algorithm.TraversalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlgorithmExecutionDispatcherTest {

    @Mock
    private AlgorithmDefinitionRepository algorithmDefinitionRepository;
    @Mock
    private GraphRepository graphRepository;
    @Mock
    private ShortestPathService shortestPathService;
    @Mock
    private MSTService mstService;
    @Mock
    private MaxCliqueService maxCliqueService;
    @Mock
    private PageRankService pageRankService;
    @Mock
    private GraphColoringService graphColoringService;
    @Mock
    private LouvainCommunityService louvainCommunityService;
    @Mock
    private TraversalService traversalService;
    @Mock
    private CodeExecutionService codeExecutionService;

    private AlgorithmExecutionDispatcher dispatcher;

    @BeforeEach
    void setup() {
        dispatcher = new AlgorithmExecutionDispatcher(
                algorithmDefinitionRepository, graphRepository, shortestPathService,
                mstService, maxCliqueService, pageRankService, graphColoringService,
                louvainCommunityService, traversalService, codeExecutionService);
    }

    @Test
    void builtinDijkstraRoutesAndEnrichesResult() {
        AlgorithmDefinition def = builtin("dijkstra");
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));
        when(shortestPathService.dijkstra(10L, "A", "C"))
                .thenReturn(AlgorithmResult.builder()
                        .success(true).path(List.of("A", "B", "C")).build());

        AlgorithmExecuteRequest req = AlgorithmExecuteRequest.builder()
                .algorithmId(1L).graphId(10L).sourceVertex("A").targetVertex("C").build();

        AlgorithmResult result = dispatcher.execute(req);

        assertTrue(result.isSuccess());
        assertEquals("O((V + E) log V)", result.getComplexity());
        assertEquals(4, result.getSteps().size());
        assertEquals("START", result.getSteps().get(0).getType());
        assertEquals("END", result.getSteps().get(result.getSteps().size() - 1).getType());
    }

    @Test
    void unimplementedBuiltinReturnsError() {
        AlgorithmDefinition def = builtin("nonexistent");
        when(algorithmDefinitionRepository.findById(2L)).thenReturn(Optional.of(def));

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(2L).graphId(10L).build());

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("Unknown builtin service"));
    }

    @Test
    void missingAlgorithmReturnsError() {
        when(algorithmDefinitionRepository.findById(99L)).thenReturn(Optional.empty());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(99L).graphId(10L).build());

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("not found"));
    }

    private AlgorithmDefinition builtin(String name) {
        AlgorithmDefinition def = new AlgorithmDefinition();
        def.setSource(AlgorithmSource.BUILTIN);
        def.setBuiltinServiceName(name);
        return def;
    }
}
