package com.graphapp.controller;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.service.BuiltinAlgorithmRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlgorithmControllerTest {

    @Mock
    private AlgorithmDefinitionRepository algorithmDefinitionRepository;

    @Mock
    private BuiltinAlgorithmRegistry builtinAlgorithmRegistry;

    private AlgorithmController controller;

    @BeforeEach
    void setup() {
        // Only the repository + registry are exercised by getAvailableAlgorithms();
        // remaining constructor deps are unused here.
        controller = new AlgorithmController(
                null, null, null, null, null, null, null, null, null,
                algorithmDefinitionRepository, builtinAlgorithmRegistry, null);
        lenient().when(builtinAlgorithmRegistry.getBuiltins()).thenReturn(List.of());
    }

    @Test
    void brokenContributedAlgorithmDoesNotHideHealthyOnes() {
        // Healthy contributed algorithm (real entity, plain JSON-free fields).
        AlgorithmDefinition healthy = AlgorithmDefinition.builder()
                .id(1L)
                .name("My Algo")
                .source(AlgorithmSource.CONTRIBUTED)
                .category("Path Finding")
                .timeComplexity("O(n)")
                .spaceComplexity("O(1)")
                .inputParameters(null)
                .build();

        // Broken contributed algorithm: Hibernate-style failure while a JSON
        // column is deserialized on entity access (here: getSource() throws).
        AlgorithmDefinition broken = mock(AlgorithmDefinition.class);
        when(broken.getSource()).thenThrow(new RuntimeException("malformed JSON"));

        when(algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED))
                .thenReturn(List.of(broken, healthy));

        List<Map<String, Object>> body = controller.getAvailableAlgorithms().getBody();

        assertEquals(1, body.size(), "one broken entity must not hide healthy algorithms");
        Map<String, Object> item = body.get(0);
        assertNotNull(item, "healthy item must be a non-null map");
        assertEquals(1L, item.get("id"), "contributed item must carry the DB primary key for /execute");
        assertEquals("my-algo", item.get("slug"));
        assertEquals("My Algo", item.get("name"));
        assertEquals("PATH_FINDING", item.get("category"), "category is normalized on read: 'Path Finding' -> 'PATH_FINDING'");
        assertEquals("O(n)", item.get("timeComplexity"));
        assertEquals("O(1)", item.get("spaceComplexity"));
        assertEquals("CONTRIBUTED", item.get("source"));
        assertEquals(false, item.get("needsSourceVertex"));
        assertEquals(false, item.get("needsTargetVertex"));
        assertTrue(item.containsKey("slug"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void contributedAlgorithmWithInputParametersReturnsThem() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(2L)
                .name("Custom Path")
                .source(AlgorithmSource.CONTRIBUTED)
                .category("Path Finding")
                .timeComplexity("O(V+E)")
                .spaceComplexity("O(V)")
                .inputParameters(List.of(
                        new com.graphapp.model.InputParameter("source", "vertex", "Source Vertex", null),
                        new com.graphapp.model.InputParameter("target", "vertex", "Target Vertex", null)))
                .build();

        when(algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED))
                .thenReturn(List.of(def));
        // Registry mock has no category-standard params; merge must pass declared params through
        when(builtinAlgorithmRegistry.mergeCategoryInputParameters("PATH_FINDING", def.getInputParameters()))
                .thenReturn(def.getInputParameters());

        List<Map<String, Object>> body = controller.getAvailableAlgorithms().getBody();
        assertEquals(1, body.size());
        Map<String, Object> item = body.get(0);
        List<?> params = (List<?>) item.get("inputParameters");
        assertNotNull(params);
        assertEquals(2, params.size());
        // InputParameter objects carry name/type via Lombok getters
        com.graphapp.model.InputParameter p0 = (com.graphapp.model.InputParameter) params.get(0);
        com.graphapp.model.InputParameter p1 = (com.graphapp.model.InputParameter) params.get(1);
        assertEquals("source", p0.getName());
        assertEquals("vertex", p0.getType());
        assertEquals("target", p1.getName());
        assertEquals("vertex", p1.getType());
    }

    @Test
    @SuppressWarnings("unchecked")
    void contributedAlgorithmWithNullInputParametersReturnsEmptyList() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(3L)
                .name("No Params Algo")
                .source(AlgorithmSource.CONTRIBUTED)
                .category("Other")
                .inputParameters(null)
                .build();

        when(algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED))
                .thenReturn(List.of(def));

        List<Map<String, Object>> body = controller.getAvailableAlgorithms().getBody();
        assertEquals(1, body.size());
        Object inputParams = body.get(0).get("inputParameters");
        assertNotNull(inputParams, "inputParameters must not be null");
        assertTrue(inputParams instanceof List, "inputParameters must be a List");
        assertTrue(((List<?>) inputParams).isEmpty(), "inputParameters must be empty when def returns null");
    }

    @Test
    @SuppressWarnings("unchecked")
    void builtinAlgorithmsPassThroughInputParametersFromRegistry() {
        Map<String, Object> builtinEntry = new java.util.LinkedHashMap<>();
        builtinEntry.put("slug", "dijkstra");
        builtinEntry.put("name", "Dijkstra");
        builtinEntry.put("category", "SHORTEST_PATH");
        builtinEntry.put("source", "BUILTIN");
        builtinEntry.put("needsSourceVertex", true);
        builtinEntry.put("needsTargetVertex", true);
        com.graphapp.model.InputParameter srcParam = com.graphapp.model.InputParameter.builder()
                .name("source").type("vertex").label("Source Vertex").build();
        com.graphapp.model.InputParameter tgtParam = com.graphapp.model.InputParameter.builder()
                .name("target").type("vertex").label("Target Vertex").build();
        builtinEntry.put("inputParameters", List.of(srcParam, tgtParam));

        when(builtinAlgorithmRegistry.getBuiltins()).thenReturn(List.of(builtinEntry));
        when(algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED))
                .thenReturn(List.of());

        List<Map<String, Object>> body = controller.getAvailableAlgorithms().getBody();
        assertEquals(1, body.size());
        Map<String, Object> item = body.get(0);
        List<?> params = (List<?>) item.get("inputParameters");
        assertNotNull(params);
        assertEquals(2, params.size());
        com.graphapp.model.InputParameter p0 = (com.graphapp.model.InputParameter) params.get(0);
        com.graphapp.model.InputParameter p1 = (com.graphapp.model.InputParameter) params.get(1);
        assertEquals("source", p0.getName());
        assertEquals("target", p1.getName());
    }

    // ===== withVisualizationType tests =====

    @Test
    void withVisualizationType_populatesWhenDefinitionExists() throws Exception {
        java.lang.reflect.Method method = AlgorithmController.class.getDeclaredMethod(
                "withVisualizationType", AlgorithmResult.class, String.class);
        method.setAccessible(true);

        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(10L)
                .builtinServiceName("dijkstra")
                .visualizationType(com.graphapp.model.VisualizationType.FINAL_PATH)
                .build();
        when(algorithmDefinitionRepository.findByBuiltinServiceName("dijkstra"))
                .thenReturn(Optional.of(def));

        AlgorithmResult input = AlgorithmResult.builder()
                .algorithmName("Dijkstra")
                .success(true)
                .build();

        AlgorithmResult result = (AlgorithmResult) method.invoke(controller, input, "dijkstra");

        assertNotNull(result);
        assertEquals(com.graphapp.model.VisualizationType.FINAL_PATH, result.getVisualizationType());
    }

    @Test
    void withVisualizationType_staysNullWhenLookupEmpty() throws Exception {
        java.lang.reflect.Method method = AlgorithmController.class.getDeclaredMethod(
                "withVisualizationType", AlgorithmResult.class, String.class);
        method.setAccessible(true);

        when(algorithmDefinitionRepository.findByBuiltinServiceName("ccpp"))
                .thenReturn(Optional.empty());

        AlgorithmResult input = AlgorithmResult.builder()
                .algorithmName("CC++")
                .success(true)
                .build();

        AlgorithmResult result = (AlgorithmResult) method.invoke(controller, input, "ccpp");

        assertNotNull(result);
        assertNull(result.getVisualizationType());
    }

    @Test
    void withVisualizationType_doesNotOverwriteExistingType() throws Exception {
        java.lang.reflect.Method method = AlgorithmController.class.getDeclaredMethod(
                "withVisualizationType", AlgorithmResult.class, String.class);
        method.setAccessible(true);

        AlgorithmResult input = AlgorithmResult.builder()
                .algorithmName("Kruskal")
                .success(true)
                .visualizationType(com.graphapp.model.VisualizationType.TRAVERSAL_TRAIL)
                .build();

        AlgorithmResult result = (AlgorithmResult) method.invoke(controller, input, "kruskal");

        assertEquals(com.graphapp.model.VisualizationType.TRAVERSAL_TRAIL, result.getVisualizationType());
    }

    @Test
    void withVisualizationType_handlesNullResult() throws Exception {
        java.lang.reflect.Method method = AlgorithmController.class.getDeclaredMethod(
                "withVisualizationType", AlgorithmResult.class, String.class);
        method.setAccessible(true);

        AlgorithmResult result = (AlgorithmResult) method.invoke(controller, (AlgorithmResult) null, "dijkstra");
        assertNull(result);
    }

}