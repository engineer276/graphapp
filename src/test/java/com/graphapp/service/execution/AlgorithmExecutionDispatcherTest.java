package com.graphapp.service.execution;

import com.graphapp.dto.AlgorithmExecuteRequest;
import com.graphapp.dto.AlgorithmResult;
import com.graphapp.dto.CodeExecutionResult;
import com.graphapp.model.Language;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.repository.GraphRepository;
import com.graphapp.service.algorithm.GraphColoringService;
import com.graphapp.service.algorithm.LabelPropagationCommunityService;
import com.graphapp.service.algorithm.MaxCliqueService;
import com.graphapp.service.algorithm.MSTService;
import com.graphapp.service.algorithm.PageRankService;
import com.graphapp.service.algorithm.ShortestPathService;
import com.graphapp.service.algorithm.TraversalService;
import com.graphapp.service.algorithm.CPSolverService;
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
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.graphapp.model.Edge;
import com.graphapp.model.Graph;
import com.graphapp.model.GraphType;
import com.graphapp.model.Vertex;
import java.lang.reflect.Method;
import java.util.ArrayList;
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
    private LabelPropagationCommunityService labelPropagationCommunityService;
    @Mock
    private TraversalService traversalService;
    @Mock
    private CodeExecutionService codeExecutionService;
    @Mock
    private CPSolverService cpsolverService;

    private AlgorithmExecutionDispatcher dispatcher;

    @BeforeEach
    void setup() {
        dispatcher = new AlgorithmExecutionDispatcher(
                algorithmDefinitionRepository, graphRepository, shortestPathService,
                mstService, maxCliqueService, pageRankService, graphColoringService,
                labelPropagationCommunityService, traversalService, codeExecutionService, cpsolverService);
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

    // -- contributed path extraction tests --

    private AlgorithmDefinition contributed(Language lang) {
        AlgorithmDefinition def = new AlgorithmDefinition();
        def.setSource(AlgorithmSource.CONTRIBUTED);
        def.setLanguage(lang);
        def.setSourceCode("print(1)");
        return def;
    }

    @Test
    void contributedStdoutWithPathBuildsPlaybackSteps() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        def.setName("Dijkstra (Python)");
        when(algorithmDefinitionRepository.findById(10L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(10L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"path\":[\"A\",\"B\",\"C\",\"D\",\"E\"]}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(10L).graphId(10L).build());

        assertTrue(result.isSuccess());
        assertEquals("Dijkstra (Python)", result.getAlgorithmName());
        assertEquals("CONTRIBUTED", result.getSource());
        assertFalse(result.getSteps().isEmpty());
        assertEquals("START", result.getSteps().get(0).getType());
        assertEquals("A", result.getSteps().get(0).getNodeId());
        assertEquals("END", result.getSteps().get(result.getSteps().size() - 1).getType());
        assertEquals("E", result.getSteps().get(result.getSteps().size() - 1).getNodeId());
    }

    @Test
    void contributedStdoutWithMstEdgesBuildsAddEdgeSteps() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(13L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(13L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"mst\":[\"A-B (1.00)\",\"B-C (2.00)\"]}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(13L).graphId(13L).build());

        assertTrue(result.isSuccess());
        assertFalse(result.getSteps().isEmpty());
        assertEquals("ADD_EDGE", result.getSteps().get(0).getType());
        assertEquals("A", result.getSteps().get(0).getFromNodeId());
        assertEquals("B", result.getSteps().get(0).getToNodeId());
        assertEquals(2, result.getSteps().size());
    }

    @Test
    void contributedJsonWithoutPathOrEdgesLeavesStepsEmpty() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(14L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(14L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"distances\":{\"A\":0,\"B\":1}}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(14L).graphId(14L).build());

        assertTrue(result.isSuccess());
        assertTrue(result.getSteps().isEmpty());
        assertTrue(result.getPath() == null);
    }

    @Test
    void contributedStdoutWithPathExtractsPath() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(10L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(10L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"distances\":{\"A\":0,\"B\":1},\"path\":[\"A\",\"B\"]}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(10L).graphId(10L).build());

        assertTrue(result.isSuccess());
        assertEquals(List.of("A", "B"), result.getPath());
    }

    @Test
    void contributedNonJsonStdoutDoesNotCrash() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(11L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(11L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("some raw text output\n")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(11L).graphId(11L).build());

        // non-JSON stdout is unusable for the frontend contract → success=false
        assertFalse(result.isSuccess());
        assertTrue(result.getPath() == null);
    }

    @Test
    void contributedJsonWithoutPathLeavesPathNull() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(12L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(12L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"distances\":{\"A\":0,\"B\":1}}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(12L).graphId(12L).build());

        assertTrue(result.isSuccess());
        assertTrue(result.getPath() == null);
    }

    @Test
    void slugBasedCpSolverReturnsSuccess() {
        when(cpsolverService.solve(eq(10L), any()))
                .thenReturn(AlgorithmResult.builder()
                        .success(true).build());

        AlgorithmExecuteRequest req = AlgorithmExecuteRequest.builder()
                .graphId(10L)
                .slug("cp-solver")
                .parameters(java.util.Map.of("variables", 3))
                .build();

        AlgorithmResult result = dispatcher.execute(req);

        assertTrue(result.isSuccess());
    }

    @Test
    void nullAlgorithmIdAndNullSlugReturnsError() {
        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().graphId(10L).build());

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("Algorithm ID or slug is required"));
    }


    // -- visualizationType forwarding tests --

    @Test
    void builtinDijkstraForwardsVisualizationTypeFromDefinition() {
        AlgorithmDefinition def = builtin("dijkstra");
        def.setVisualizationType(com.graphapp.model.VisualizationType.FINAL_PATH);
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.findByBuiltinServiceName("dijkstra"))
                .thenReturn(Optional.of(def));
        when(shortestPathService.dijkstra(10L, "A", "C"))
                .thenReturn(AlgorithmResult.builder()
                        .success(true).path(List.of("A", "B", "C")).build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder()
                        .algorithmId(1L).graphId(10L).sourceVertex("A").targetVertex("C").build());

        assertEquals(com.graphapp.model.VisualizationType.FINAL_PATH, result.getVisualizationType());
    }

    @Test
    void builtinBfsForwardsTraversalTrailVisualizationType() {
        AlgorithmDefinition def = builtin("bfs");
        def.setVisualizationType(com.graphapp.model.VisualizationType.TRAVERSAL_TRAIL);
        when(algorithmDefinitionRepository.findById(2L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.findByBuiltinServiceName("bfs"))
                .thenReturn(Optional.of(def));
        when(traversalService.bfs(10L, "A"))
                .thenReturn(AlgorithmResult.builder()
                        .success(true).result(List.of("A", "B")).build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder()
                        .algorithmId(2L).graphId(10L).sourceVertex("A").build());

        assertEquals(com.graphapp.model.VisualizationType.TRAVERSAL_TRAIL, result.getVisualizationType());
    }

    @Test
    void slugBasedBuiltinForwardsVisualizationType() {
        AlgorithmDefinition def = builtin("dijkstra");
        def.setVisualizationType(com.graphapp.model.VisualizationType.FINAL_PATH);
        when(algorithmDefinitionRepository.findByBuiltinServiceName("dijkstra"))
                .thenReturn(Optional.of(def));
        when(shortestPathService.dijkstra(10L, "A", "C"))
                .thenReturn(AlgorithmResult.builder()
                        .success(true).path(List.of("A", "B", "C")).build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder()
                        .slug("dijkstra").graphId(10L).sourceVertex("A").targetVertex("C").build());

        assertEquals(com.graphapp.model.VisualizationType.FINAL_PATH, result.getVisualizationType());
    }

    @Test
    void contributedAlgorithmForwardsVisualizationType() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        def.setName("My Contributed Algo");
        def.setVisualizationType(com.graphapp.model.VisualizationType.FINAL_PATH);
        when(algorithmDefinitionRepository.findById(20L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(20L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"path\":[\"A\",\"B\"]}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(20L).graphId(20L).build());

        assertEquals(com.graphapp.model.VisualizationType.FINAL_PATH, result.getVisualizationType());
    }


    // === NEW: todo 7 - serializeGraph + executeContributed tests ===

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    void serializeGraph_emitsObjectVertices() throws Exception {
        // Build domain Graph with vertices A,B,C and edges A-B(1.5), B-C(2.0)
        Graph graph = Graph.builder()
                .id(1L).name("test").type(GraphType.UNDIRECTED).weighted(true).build();
        graph.setVertices(new ArrayList<>());
        graph.setEdges(new ArrayList<>());
        Vertex a = Vertex.builder().label("A").graph(graph).build();
        Vertex b = Vertex.builder().label("B").graph(graph).build();
        Vertex c = Vertex.builder().label("C").graph(graph).build();
        graph.getVertices().addAll(java.util.List.of(a, b, c));
        graph.getEdges().add(Edge.builder().source(a).target(b).weight(1.5).graph(graph).build());
        graph.getEdges().add(Edge.builder().source(b).target(c).weight(2.0).graph(graph).build());

        // Access private serializeGraph via reflection
        Method serializeMethod = AlgorithmExecutionDispatcher.class
                .getDeclaredMethod("serializeGraph", Graph.class, String.class, String.class);
        serializeMethod.setAccessible(true);
        String json = (String) serializeMethod.invoke(dispatcher, graph, "A", "C");

        JsonNode root = OBJECT_MAPPER.readTree(json);
        // vertices[0] should be {id:"A", label:"A"}, not a bare string
        assertEquals("A", root.get("vertices").get(0).get("id").asText());
        assertEquals("A", root.get("vertices").get(0).get("label").asText());
        // edges[0] should be {from:"A", to:"B", weight:1.5}
        assertEquals("A", root.get("edges").get(0).get("from").asText());
        assertEquals("B", root.get("edges").get(0).get("to").asText());
        assertEquals(1.5, root.get("edges").get(0).get("weight").asDouble(), 1e-9);
        assertEquals("A", root.get("source").asText());
        assertEquals("C", root.get("target").asText());
    }

    @Test
    void serializeGraph_emptyGraph() throws Exception {
        Graph graph = Graph.builder()
                .id(2L).name("empty").type(GraphType.UNDIRECTED).weighted(true).build();
        graph.setVertices(new ArrayList<>());
        graph.setEdges(new ArrayList<>());

        Method serializeMethod = AlgorithmExecutionDispatcher.class
                .getDeclaredMethod("serializeGraph", Graph.class, String.class, String.class);
        serializeMethod.setAccessible(true);
        String json = (String) serializeMethod.invoke(dispatcher, graph, "A", "C");

        JsonNode root = OBJECT_MAPPER.readTree(json);
        assertEquals(0, root.get("vertices").size());
        assertEquals(0, root.get("edges").size());
        assertEquals("A", root.get("source").asText());
        assertEquals("C", root.get("target").asText());
    }

    @Test
    void executeContributed_parsesStructuredResult() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(30L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(30L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"success\":true,\"path\":[\"A\",\"B\"],\"totalWeight\":2.0}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(30L).graphId(30L).build());

        assertTrue(result.getResult() instanceof JsonNode);
        assertEquals(List.of("A", "B"), result.getPath());
        assertEquals(2.0, result.getTotalWeight(), 1e-9);
        assertTrue(result.isSuccess());
    }

    @Test
    void executeContributed_usesContributorStepsWhenPresent() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(31L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(31L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"success\":true,\"path\":[\"A\",\"B\"],\"steps\":[{\"type\":\"VISIT\",\"nodeId\":\"B\",\"fromNodeId\":\"A\",\"toNodeId\":\"B\",\"description\":\"Visit B\"}]}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(31L).graphId(31L).build());

        assertEquals(1, result.getSteps().size());
        assertEquals("VISIT", result.getSteps().get(0).getType());
        assertEquals("B", result.getSteps().get(0).getNodeId());
    }

    @Test
    void executeContributed_synthesizesStepsWhenAbsent() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(32L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(32L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"success\":true,\"path\":[\"A\",\"B\",\"C\"]}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(32L).graphId(32L).build());

        assertFalse(result.getSteps().isEmpty());
        assertEquals("START", result.getSteps().get(0).getType());
    }

    @Test
    void executeContributed_handlesNonJsonStdoutGracefully() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(33L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(33L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("not json at all")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(33L).graphId(33L).build());

        assertEquals("not json at all", result.getResult());
        assertFalse(result.isSuccess());
        assertDoesNotThrow(() -> dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(33L).graphId(33L).build()));
    }

    @Test
    void executeContributed_forwardsTotalWeightAndStatistics() {
        AlgorithmDefinition def = contributed(Language.PYTHON);
        when(algorithmDefinitionRepository.findById(34L)).thenReturn(Optional.of(def));
        when(graphRepository.findById(34L)).thenReturn(Optional.empty());
        when(codeExecutionService.execute(eq(Language.PYTHON), any(), any()))
                .thenReturn(CodeExecutionResult.builder()
                        .success(true)
                        .stdout("{\"success\":true,\"path\":[\"A\",\"B\"],\"totalWeight\":3.0,\"statistics\":{\"iterations\":5}}")
                        .build());

        AlgorithmResult result = dispatcher.execute(
                AlgorithmExecuteRequest.builder().algorithmId(34L).graphId(34L).build());

        assertEquals(3.0, result.getTotalWeight(), 1e-9);
        assertNotNull(result.getStatistics());
        assertEquals(5, result.getStatistics().get("iterations"));
    }

        private AlgorithmDefinition builtin(String name) {
        AlgorithmDefinition def = new AlgorithmDefinition();
        def.setSource(AlgorithmSource.BUILTIN);
        def.setBuiltinServiceName(name);
        return def;
    }
}
