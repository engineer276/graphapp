package com.graphapp.service.algorithm.comparison;

import com.graphapp.config.JwtAuthenticationFilter;
import com.graphapp.controller.AlgorithmController;
import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.model.Graph;
import com.graphapp.model.GraphType;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.repository.GraphRepository;
import com.graphapp.service.BuiltinAlgorithmRegistry;
import com.graphapp.service.algorithm.ConstrainedClusteringService;
import com.graphapp.service.algorithm.GraphColoringService;
import com.graphapp.service.algorithm.LabelPropagationCommunityService;
import com.graphapp.service.algorithm.MSTService;
import com.graphapp.service.algorithm.MaxCliqueService;
import com.graphapp.service.algorithm.PageRankService;
import com.graphapp.service.algorithm.ShortestPathService;
import com.graphapp.service.algorithm.TraversalService;
import com.graphapp.service.execution.AlgorithmExecutionDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test for the /compare endpoint: real AlgorithmController +
 * AlgorithmComparisonService + BuiltinAlgorithmRegistry + validator + extractor,
 * with only the dispatcher and repositories mocked at the boundary.
 * <p>
 * Security filters are disabled (addFilters = false) because spring-security-test
 * is not on the test classpath; the /compare authorization is covered elsewhere.
 */
@WebMvcTest(controllers = AlgorithmController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class))
@AutoConfigureMockMvc(addFilters = false)
@Import({AlgorithmComparisonService.class, BuiltinAlgorithmRegistry.class,
        ComparisonRequestValidator.class, ComparisonMetricExtractor.class})
class AlgorithmCompareIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // Controller deps not exercised by /compare (must exist for construction)
    @MockBean private ShortestPathService shortestPathService;
    @MockBean private MSTService mstService;
    @MockBean private MaxCliqueService maxCliqueService;
    @MockBean private PageRankService pageRankService;
    @MockBean private GraphColoringService graphColoringService;
    @MockBean private LabelPropagationCommunityService labelPropagationCommunityService;
    @MockBean private TraversalService traversalService;
    @MockBean private ConstrainedClusteringService constrainedClusteringService;

    // Service-stack boundary: mocked
    @MockBean private AlgorithmExecutionDispatcher dispatcher;
    @MockBean private AlgorithmDefinitionRepository algorithmDefinitionRepository;
    @MockBean private GraphRepository graphRepository;

    private static final String COMPARE_URL = "/api/user/algorithms/compare";

    @Test
    void happyPath_twoTraversalBuiltins_returnsBothSuccessAndFastest() throws Exception {
        when(graphRepository.findById(1L))
                .thenReturn(Optional.of(Graph.builder().id(1L).type(GraphType.UNDIRECTED).build()));
        when(dispatcher.execute(any()))
                .thenReturn(AlgorithmResult.builder().algorithmName("BFS").success(true).executionTimeMs(5L).build(),
                        AlgorithmResult.builder().algorithmName("DFS").success(true).executionTimeMs(3L).build());

        mockMvc.perform(post(COMPARE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "graphId": 1,
                                  "category": "TRAVERSAL",
                                  "slugs": ["bfs", "dfs"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.entries[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$.entries[1].status").value("SUCCESS"))
                .andExpect(jsonPath("$.summary.fastestAlgorithm").value("Depth-First Search"))
                .andExpect(jsonPath("$.recommendation", containsString("Depth-First Search")));

        verify(dispatcher, times(2)).execute(any());
    }

    @Test
    void fiveContributedAlgorithms_failFastOnProjectedTimeout() throws Exception {
        List<AlgorithmDefinition> defs = IntStream.rangeClosed(1, 5)
                .mapToObj(i -> AlgorithmDefinition.builder()
                        .id((long) i)
                        .name("Contributed " + i)
                        .source(AlgorithmSource.CONTRIBUTED)
                        .category("SHORTEST_PATH")
                        .timeComplexity("O(n)")
                        .spaceComplexity("O(1)")
                        .supportedGraphTypes(List.of("UNDIRECTED", "DIRECTED"))
                        .build())
                .toList();
        when(algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED)).thenReturn(defs);

        mockMvc.perform(post(COMPARE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "graphId": 1,
                                  "category": "SHORTEST_PATH",
                                  "algorithmIds": [1, 2, 3, 4, 5]
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(dispatcher, times(0)).execute(any());
    }

    @Test
    void mixedCategorySlugs_onlyRunsMatchingCategory() throws Exception {
        when(graphRepository.findById(1L))
                .thenReturn(Optional.of(Graph.builder().id(1L).type(GraphType.UNDIRECTED).build()));
        when(dispatcher.execute(any()))
                .thenReturn(AlgorithmResult.builder().algorithmName("Dijkstra").success(true).executionTimeMs(4L).build());

        mockMvc.perform(post(COMPARE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "graphId": 1,
                                  "category": "SHORTEST_PATH",
                                  "slugs": ["dijkstra", "bfs"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(1))
                .andExpect(jsonPath("$.entries[0].algorithmName").value("Dijkstra Shortest Path"))
                .andExpect(jsonPath("$.entries[0].status").value("SUCCESS"));

        verify(dispatcher, times(1)).execute(any());
    }
}