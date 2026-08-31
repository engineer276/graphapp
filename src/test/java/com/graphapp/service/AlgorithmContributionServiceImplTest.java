package com.graphapp.service;

import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.dto.AlgorithmSubmitRequest;
import com.graphapp.dto.CodeExecutionResult;
import com.graphapp.dto.ReviewRequest;
import com.graphapp.dto.TestCaseResult;
import com.graphapp.dto.TestCaseRunResult;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.model.Language;
import com.graphapp.model.VisualizationType;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.service.execution.TestCaseRunner;
import com.graphapp.service.execution.CodeExecutionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.junit.jupiter.api.AfterEach;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlgorithmContributionServiceImplTest {

    @Mock
    private AlgorithmDefinitionRepository algorithmDefinitionRepository;
    @Mock
    private TestCaseRunner testCaseRunner;
    @Mock
    private AuthService authService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private com.graphapp.repository.UserRepository userRepository;
    @Mock
    private BuiltinAlgorithmRegistry builtinAlgorithmRegistry;
    @Mock
    private CodeExecutionService codeExecutionService;

    private AlgorithmContributionServiceImpl service;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("test@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        lenient().when(authService.userIdFromEmail(any())).thenReturn(Optional.of(5L));
        service = new AlgorithmContributionServiceImpl(
                algorithmDefinitionRepository, testCaseRunner, new ObjectMapper(), authService,
                notificationService, userRepository, builtinAlgorithmRegistry, codeExecutionService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }


    // -- visualizationType shape validation tests --

    @Test
    void reviewApprovesWhenVisualizationTypeShapeMatches() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(2L).name("ShortestPath Algo").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.PENDING_REVIEW).processingLogic("print(1)")
                .language(Language.PYTHON)
                .visualizationType(com.graphapp.model.VisualizationType.FINAL_PATH).build();
        when(algorithmDefinitionRepository.findById(2L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        // smoke test passes
        when(codeExecutionService.execute(any(), any(), any()))
                .thenReturn(CodeExecutionResult.builder().success(true)
                        .stdout("{\"path\":[\"A\",\"B\",\"C\"]}")
                        .build());

        AlgorithmDefinitionDTO dto = service.review(2L, ReviewRequest.builder().action("APPROVE").build());

        assertEquals("APPROVED", dto.getStatus());
    }

    @Test
    void reviewAutoRejectsWhenVisualizationTypeShapeMismatch() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(3L).name("Bad Algo").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.PENDING_REVIEW).processingLogic("print(1)")
                .language(Language.PYTHON)
                .visualizationType(com.graphapp.model.VisualizationType.FINAL_PATH).build();
        when(algorithmDefinitionRepository.findById(3L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        // smoke test passes, but output has no "path" key — mismatch with FINAL_PATH
        when(codeExecutionService.execute(any(), any(), any()))
                .thenReturn(CodeExecutionResult.builder().success(true)
                        .stdout("{\"edges\":[{\"from\":\"A\",\"to\":\"B\"}]}")
                        .build());

        AlgorithmDefinitionDTO dto = service.review(3L, ReviewRequest.builder().action("APPROVE").build());

        assertEquals("REJECTED", dto.getStatus());
        assertTrue(dto.getReviewFeedback().contains("visualizationType"));
        assertTrue(dto.getReviewFeedback().contains("mismatch"));
    }

    @Test
    void reviewApprovesWhenVisualizationTypeIsNull() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(4L).name("Legacy Algo").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.PENDING_REVIEW).processingLogic("print(1)")
                .language(Language.PYTHON)
                .visualizationType(null).build();
        when(algorithmDefinitionRepository.findById(4L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(codeExecutionService.execute(any(), any(), any()))
                .thenReturn(CodeExecutionResult.builder().success(true).build());

        AlgorithmDefinitionDTO dto = service.review(4L, ReviewRequest.builder().action("APPROVE").build());

        assertEquals("APPROVED", dto.getStatus());
    }

    @Test
    void reviewApprovesFinalSubgraphWhenEdgesKeyPresent() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(5L).name("MST Algo").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.PENDING_REVIEW).processingLogic("print(1)")
                .language(Language.PYTHON)
                .visualizationType(com.graphapp.model.VisualizationType.FINAL_SUBGRAPH).build();
        when(algorithmDefinitionRepository.findById(5L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(codeExecutionService.execute(any(), any(), any()))
                .thenReturn(CodeExecutionResult.builder().success(true)
                        .stdout("{\"edges\":[{\"from\":\"A\",\"to\":\"B\",\"weight\":1.0}]}")
                        .build());

        AlgorithmDefinitionDTO dto = service.review(5L, ReviewRequest.builder().action("APPROVE").build());

        assertEquals("APPROVED", dto.getStatus());
    }

    @Test
    void reviewAutoRejectsTraversalTrailWhenStepsKeyMissing() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(6L).name("Traversal Algo").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.PENDING_REVIEW).processingLogic("print(1)")
                .language(Language.PYTHON)
                .visualizationType(com.graphapp.model.VisualizationType.TRAVERSAL_TRAIL).build();
        when(algorithmDefinitionRepository.findById(6L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(codeExecutionService.execute(any(), any(), any()))
                .thenReturn(CodeExecutionResult.builder().success(true)
                        .stdout("{\"path\":[\"A\",\"B\"]}")
                        .build());

        AlgorithmDefinitionDTO dto = service.review(6L, ReviewRequest.builder().action("APPROVE").build());

        assertEquals("REJECTED", dto.getStatus());
        assertTrue(dto.getReviewFeedback().contains("Expected 'steps' or 'visited'"));
    }

    @Test
    void toDtoMapsSubmitterAndReviewerIds() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(42L)
                .name("Test")
                .source(AlgorithmSource.CONTRIBUTED)
                .status(ApprovalStatus.APPROVED)
                .submittedBy(5L)
                .reviewedBy(7L)
                .qualityRating(4)
                .reviewFeedback("ok")
                .createdAt(LocalDateTime.of(2026, 1, 1, 0, 0))
                .updatedAt(LocalDateTime.of(2026, 1, 2, 0, 0))
                .build();

        AlgorithmDefinitionDTO dto = service.toDto(def);

        assertEquals(42L, dto.getId());
        assertEquals("Test", dto.getName());
        assertEquals("APPROVED", dto.getStatus());
        assertEquals(5L, dto.getSubmittedBy());
        assertEquals(7L, dto.getReviewedBy());
        assertEquals(4, dto.getQualityRating());
    }

    @Test
    void runTestsReturnsAllPassedTrueWhenAllTestsPass() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.DRAFT).sourceCode("print('hello')")
                .language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));

        List<Map<String, String>> testCases = List.of(
                Map.of("input", "1", "expectedOutput", "2"),
                Map.of("input", "3", "expectedOutput", "4")
        );

        TestCaseRunResult runResult = TestCaseRunResult.builder()
                .results(List.of(
                        TestCaseResult.builder().testCaseIndex(0).passed(true).build(),
                        TestCaseResult.builder().testCaseIndex(1).passed(true).build()
                ))
                .allPassed(true)
                .build();

        when(testCaseRunner.runTests(argThat(d ->
                "print('hello')".equals(d.getSourceCode())), any())).thenReturn(runResult);

        Map<String, Object> result = service.runTests(1L, testCases, "print('hello')", Language.PYTHON);

        assertEquals(true, result.get("allPassed"));
        assertEquals("All tests passed", result.get("message"));
        assertNotNull(result.get("results"));
        assertEquals(2, ((List<?>) result.get("results")).size());
    }

    @Test
    void runTestsReturnsAllPassedFalseWhenSomeTestsFail() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.DRAFT).sourceCode("print('hello')")
                .language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));

        List<Map<String, String>> testCases = List.of(
                Map.of("input", "1", "expectedOutput", "3")
        );

        TestCaseRunResult runResult = TestCaseRunResult.builder()
                .results(List.of(
                        TestCaseResult.builder().testCaseIndex(0).passed(false)
                                .actualOutput("").expectedOutput("3")
                                .log("compilation error").build()
                ))
                .allPassed(false)
                .build();

        when(testCaseRunner.runTests(argThat(d ->
                "print('hello')".equals(d.getSourceCode())), any())).thenReturn(runResult);

        Map<String, Object> result = service.runTests(1L, testCases, "print('hello')", Language.PYTHON);

        assertEquals(false, result.get("allPassed"));
        assertEquals("Some tests failed", result.get("message"));
        assertEquals(1, ((List<?>) result.get("results")).size());
        TestCaseResult tcr = ((List<TestCaseResult>) result.get("results")).get(0);
        assertFalse(tcr.isPassed());
        assertEquals("compilation error", tcr.getLog());
    }

    @Test
    void runTestsReturnsAllPassedTrueWhenNoTestCases() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.DRAFT).sourceCode("print('hello')")
                .language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));

        Map<String, Object> result = service.runTests(1L, List.of(), null, null);

        assertEquals(true, result.get("allPassed"));
        assertEquals("No test cases to run", result.get("message"));
    }

    @Test
    void runTestsReturnsErrorWhenSourceCodeIsEmpty() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.DRAFT).sourceCode("")
                .processingLogic("").language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));

        Map<String, Object> result = service.runTests(1L, List.of(
                Map.of("input", "1", "expectedOutput", "2")), "", Language.PYTHON);

        assertEquals(false, result.get("allPassed"));
        assertTrue(result.get("message").toString().contains("No implementation code"));
        assertTrue(((List<?>) result.get("results")).isEmpty());
    }

    @Test
    void runTestsReturnsAllPassedTrueWhenNullTestCases() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.DRAFT).sourceCode("print('hello')")
                .language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));

        Map<String, Object> result = service.runTests(1L, null, null, null);

        assertEquals(true, result.get("allPassed"));
        assertEquals("No test cases to run", result.get("message"));
    }

    @Test
    void runTestsUsesPassedSourceCodeWhenProvided() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.DRAFT).sourceCode("").language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));

        when(testCaseRunner.runTests(argThat(d ->
                "print('from_param')".equals(d.getSourceCode())), any())).thenReturn(
                TestCaseRunResult.builder().results(List.of()).allPassed(true).build());

        Map<String, Object> result = service.runTests(1L, List.of(
                Map.of("input", "", "expectedOutput", "x")), "print('from_param')", Language.PYTHON);

        assertEquals(true, result.get("allPassed"));
    }

    @Test
    void runTestsDefaultsToJavaWhenLanguageIsNull() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.DRAFT).sourceCode("class Solution {}")
                .build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));

        when(testCaseRunner.runTests(argThat(d ->
                Language.JAVA == d.getLanguage() &&
                "class Solution {}".equals(d.getSourceCode())), any())).thenReturn(
                TestCaseRunResult.builder().results(List.of()).allPassed(true).build());

        Map<String, Object> result = service.runTests(1L, List.of(
                Map.of("input", "", "expectedOutput", "")), null, null);

        assertEquals(true, result.get("allPassed"));
    }

    @Test
    void runTestsSerializesResultsWithJackson() throws Exception {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.DRAFT).sourceCode("print('hello')")
                .language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));

        TestCaseResult tcr = TestCaseResult.builder()
                .testCaseIndex(0).passed(false)
                .actualOutput("")
                .expectedOutput("2")
                .log("stderr output")
                .build();

        when(testCaseRunner.runTests(argThat(d ->
                "print('hello')".equals(d.getSourceCode())), any()))
                .thenReturn(TestCaseRunResult.builder()
                        .results(List.of(tcr))
                        .allPassed(false)
                        .build());

        Map<String, Object> result = service.runTests(1L, List.of(
                Map.of("input", "1", "expectedOutput", "2")), "print('hello')", Language.PYTHON);

        // Verify Jackson can serialize the result map without producing empty/nulls
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(result);

        assertTrue(json.contains("allPassed"));
        assertTrue(json.contains("results"));
        assertTrue(json.contains("testCaseIndex"));
        assertTrue(json.contains("passed"));
        assertTrue(json.contains("actualOutput"));
        assertTrue(json.contains("expectedOutput"));
        assertTrue(json.contains("log"));
        assertTrue(json.contains("stderr output"));
    }

    @Test
    void reviewApprovesWhenSmokeTestPasses() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.PENDING_REVIEW).processingLogic("print(1)")
                .language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(codeExecutionService.execute(any(), any(), any()))
                .thenReturn(CodeExecutionResult.builder().success(true).build());

        AlgorithmDefinitionDTO dto = service.review(1L, ReviewRequest.builder().action("APPROVE").build());

        assertEquals("APPROVED", dto.getStatus());
    }

    @Test
    void reviewAutoRejectsWhenSmokeTestFails() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.PENDING_REVIEW).processingLogic("for u,v,w in data['edges']: pass")
                .language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(codeExecutionService.execute(any(), any(), any()))
                .thenReturn(CodeExecutionResult.builder().success(false).stderr("KeyError: 'from'").build());

        AlgorithmDefinitionDTO dto = service.review(1L, ReviewRequest.builder().action("APPROVE").build());

        assertEquals("REJECTED", dto.getStatus());
        assertTrue(dto.getReviewFeedback().contains("Auto-rejected"));
    }

    @Test
    void reviewDoesNotBlockWhenSmokeInfraMissing() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(1L).name("Test").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.PENDING_REVIEW).processingLogic("print(1)")
                .language(Language.PYTHON).build();
        when(algorithmDefinitionRepository.findById(1L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(codeExecutionService.execute(any(), any(), any()))
                .thenReturn(CodeExecutionResult.builder().success(false)
                        .stderr("Docker is not available on this host. Sandbox execution is disabled.").build());

        AlgorithmDefinitionDTO dto = service.review(1L, ReviewRequest.builder().action("APPROVE").build());

        assertEquals("APPROVED", dto.getStatus());
    }

    // -- visualizationType round-trip tests (new for this task) --

    @Test
    void toDtoRoundTripPreservesVisualizationType() {
        AlgorithmDefinition entity = AlgorithmDefinition.builder()
                .id(10L)
                .name("PathAlgo")
                .description("Finds shortest path")
                .category("SHORTEST_PATH")
                .source(AlgorithmSource.CONTRIBUTED)
                .status(ApprovalStatus.PENDING_REVIEW)
                .language(Language.PYTHON)
                .visualizationType(VisualizationType.FINAL_PATH)
                .submittedBy(5L)
                .build();
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AlgorithmDefinition saved = algorithmDefinitionRepository.save(entity);
        AlgorithmDefinitionDTO dto = service.toDto(saved);

        assertEquals(VisualizationType.FINAL_PATH, dto.getVisualizationType());
    }

    @Test
    void updatePersistsChangedVisualizationType() {
        AlgorithmDefinition existing = AlgorithmDefinition.builder()
                .id(11L)
                .name("EvolvingAlgo")
                .source(AlgorithmSource.CONTRIBUTED)
                .status(ApprovalStatus.DRAFT)
                .submittedBy(5L)
                .visualizationType(VisualizationType.TRAVERSAL_TRAIL)
                .build();
        when(algorithmDefinitionRepository.findById(11L)).thenReturn(Optional.of(existing));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AlgorithmSubmitRequest updateRequest = AlgorithmSubmitRequest.builder()
                .name("EvolvingAlgo")
                .category("TRAVERSAL")
                .language(Language.PYTHON)
                .visualizationType(VisualizationType.FINAL_PATH)
                .submittedBy(5L)
                .build();

        AlgorithmDefinitionDTO dto = service.update(11L, updateRequest);

        assertEquals(VisualizationType.FINAL_PATH, dto.getVisualizationType());
    }

    @Test
    void updatePreservesNullVisualizationType() {
        AlgorithmDefinition existing = AlgorithmDefinition.builder()
                .id(12L)
                .name("NullVisAlgo")
                .source(AlgorithmSource.CONTRIBUTED)
                .status(ApprovalStatus.DRAFT)
                .submittedBy(5L)
                .visualizationType(VisualizationType.COMMUNITY_CLUSTER)
                .build();
        when(algorithmDefinitionRepository.findById(12L)).thenReturn(Optional.of(existing));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AlgorithmSubmitRequest updateRequest = AlgorithmSubmitRequest.builder()
                .name("NullVisAlgo")
                .category("COMMUNITY")
                .language(Language.JAVA)
                .submittedBy(5L)
                .build();

        AlgorithmDefinitionDTO dto = service.update(12L, updateRequest);

        assertNull(dto.getVisualizationType());
    }

    @Test
    void reviewApprovesShapeValidationForContributedWithFinalPath() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(7L).name("ContribPathAlgo").source(AlgorithmSource.CONTRIBUTED).submittedBy(5L)
                .status(ApprovalStatus.PENDING_REVIEW).processingLogic("print('{\"path\":[\"A\"]}')")
                .language(Language.PYTHON)
                .visualizationType(VisualizationType.FINAL_PATH).build();
        when(algorithmDefinitionRepository.findById(7L)).thenReturn(Optional.of(def));
        when(algorithmDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(codeExecutionService.execute(any(), any(), any()))
                .thenReturn(CodeExecutionResult.builder().success(true)
                        .stdout("{\"path\":[\"A\",\"B\"]}")
                        .build());

        AlgorithmDefinitionDTO dto = service.review(7L, ReviewRequest.builder().action("APPROVE").build());

        assertEquals("APPROVED", dto.getStatus());
        assertEquals(VisualizationType.FINAL_PATH, dto.getVisualizationType());
    }
}