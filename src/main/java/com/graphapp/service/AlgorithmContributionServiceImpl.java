package com.graphapp.service;

import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.dto.AlgorithmSubmitRequest;
import com.graphapp.dto.ReviewRequest;
import com.graphapp.dto.TestCaseRunResult;
import com.graphapp.dto.CodeExecutionResult;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.AlgorithmSource;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.model.Language;
import com.graphapp.model.VisualizationType;
import com.graphapp.model.Role;
import com.graphapp.model.TestCase;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.repository.UserRepository;
import com.graphapp.service.execution.TestCaseRunner;
import com.graphapp.service.execution.CodeExecutionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.graphapp.service.AuthService;

@Service
@RequiredArgsConstructor
public class AlgorithmContributionServiceImpl implements AlgorithmContributionService {

    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;
    private final TestCaseRunner testCaseRunner;
    private final ObjectMapper objectMapper;
    private final AuthService authService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final BuiltinAlgorithmRegistry builtinAlgorithmRegistry;
    private final CodeExecutionService codeExecutionService;

    private Long currentUserId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return authService.userIdFromEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));
    }

    private boolean isAdmin() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @Override
    public AlgorithmDefinitionDTO submit(AlgorithmSubmitRequest request) {
        validateSlugNotBuiltin(request.getName());
        request.setSubmittedBy(currentUserId());
        AlgorithmDefinition def = toEntity(request);
        def.setStatus(ApprovalStatus.PENDING_REVIEW);
        return toDto(algorithmDefinitionRepository.save(def));
    }

    @Override
    public AlgorithmDefinitionDTO saveDraft(AlgorithmSubmitRequest request) {
        validateSlugNotBuiltin(request.getName());
        request.setSubmittedBy(currentUserId());
        AlgorithmDefinition def = toEntity(request);
        def.setStatus(ApprovalStatus.DRAFT);
        return toDto(algorithmDefinitionRepository.save(def));
    }

    /**
     * Rejects submission if the algorithm name (when converted to slug form)
     * collides with a built-in algorithm slug.
     */
    private void validateSlugNotBuiltin(String name) {
        if (name == null || name.isBlank()) return;
        String slug = name.toLowerCase().replaceAll("\\s+", "-");
        if (builtinAlgorithmRegistry.getBuiltinSlugs().contains(slug)) {
            throw new IllegalArgumentException(
                    "Algorithm name '" + name + "' conflicts with a built-in algorithm. "
                    + "Please choose a different name.");
        }
    }

    @Override
    public Page<AlgorithmDefinitionDTO> listByStatus(ApprovalStatus status, Pageable pageable) {
        return algorithmDefinitionRepository.findByStatus(status, pageable).map(this::toDto);
    }

    @Override
    public Page<AlgorithmDefinitionDTO> listPending(Pageable pageable) {
        return listByStatus(ApprovalStatus.PENDING_REVIEW, pageable);
    }

    @Override
    public List<AlgorithmDefinitionDTO> listMine() {
        return algorithmDefinitionRepository.findBySubmittedBy(currentUserId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public AlgorithmDefinitionDTO getDetail(Long id) {
        AlgorithmDefinition def = algorithmDefinitionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Algorithm definition not found: " + id));
        if (!isAdmin() && !def.getSubmittedBy().equals(currentUserId())) {
            throw new RuntimeException("Access denied: you do not own this algorithm definition");
        }
        return toDto(def);
    }

    @Override
    public AlgorithmDefinitionDTO update(Long id, AlgorithmSubmitRequest request) {
        AlgorithmDefinition def = algorithmDefinitionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Algorithm definition not found: " + id));
        if (!def.getSubmittedBy().equals(currentUserId())) {
            throw new RuntimeException("Access denied: you do not own this algorithm definition");
        }
        def.setName(request.getName());
        def.setDescription(request.getDescription());
        def.setCategory(request.getCategory());
        def.setTimeComplexity(request.getTimeComplexity());
        def.setSpaceComplexity(request.getSpaceComplexity());
        def.setSupportedGraphTypes(request.getSupportedGraphTypes());
        def.setInputParameters(request.getInputParameters());
        def.setProcessingLogic(request.getProcessingLogic());
        def.setSourceCode(null);
        def.setLanguage(request.getLanguage());
        def.setTestCases(request.getTestCases());
        def.setVisualizationConfig(request.getVisualizationConfig());
        def.setVisualizationType(request.getVisualizationType());
        def.setSubmittedBy(request.getSubmittedBy());
        return toDto(algorithmDefinitionRepository.save(def));
    }

    @Override
    public void delete(Long id) {
        AlgorithmDefinition def = algorithmDefinitionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Algorithm definition not found: " + id));
        if (!def.getSubmittedBy().equals(currentUserId())) {
            throw new RuntimeException("Access denied: you do not own this algorithm definition");
        }
        algorithmDefinitionRepository.deleteById(id);
    }

    @Override
    public Map<String, Object> runTests(Long id, List<Map<String, String>> testCases, String sourceCode, Language language) {
        AlgorithmDefinition def = algorithmDefinitionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Algorithm definition not found: " + id));
        if (!def.getSubmittedBy().equals(currentUserId())) {
            throw new RuntimeException("Access denied: you do not own this algorithm definition");
        }

        if (testCases == null || testCases.isEmpty()) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("allPassed", true);
            result.put("message", "No test cases to run");
            result.put("results", List.of());
            return result;
        }

        String source = sourceCode;
        if (source == null || source.isBlank()) {
            source = def.getSourceCode();
        }
        if (source == null || source.isBlank()) {
            source = def.getProcessingLogic();
        }
        if (source == null || source.isBlank()) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("allPassed", false);
            result.put("message", "No implementation code provided. Write algorithm code before running tests.");
            result.put("results", List.of());
            return result;
        }

        List<TestCase> tcList = testCases.stream()
                .map(m -> TestCase.builder()
                        .input(m.get("input"))
                        .expectedOutput(m.get("expectedOutput"))
                        .build())
                .toList();

        if (def.getSourceCode() == null || def.getSourceCode().isBlank()) {
            def.setSourceCode(null);
        }
        Language lang = language != null ? language : def.getLanguage();
        if (lang == null) {
            lang = com.graphapp.model.Language.JAVA;
        }
        def.setLanguage(lang);

        // Use a separate definition object with the overridden values for execution
        AlgorithmDefinition execDef = AlgorithmDefinition.builder()
                .id(def.getId())
                .name(def.getName())
                .source(def.getSource())
                .sourceCode(source)
                .language(lang)
                .processingLogic(def.getProcessingLogic())
                .build();

        TestCaseRunResult runResult = testCaseRunner.runTests(execDef, tcList);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("allPassed", runResult.isAllPassed());
        result.put("message", runResult.isAllPassed() ? "All tests passed" : "Some tests failed");
        result.put("results", runResult.getResults());
        return result;
    }

    @Override
    public AlgorithmDefinitionDTO review(Long id, ReviewRequest request) {
        if (!isAdmin()) {
            throw new RuntimeException("Access denied: admin role required to review contributions");
        }
        AlgorithmDefinition def = algorithmDefinitionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Algorithm definition not found: " + id));

        ApprovalStatus status;
        String actionLabel;
        switch (request.getAction() == null ? "" : request.getAction().toUpperCase()) {
            case "APPROVE" -> {
                String smokeError = smokeTestCode(def);
                if (smokeError != null) {
                    status = ApprovalStatus.REJECTED;
                    actionLabel = "rejected";
                    String existing = request.getFeedback();
                    String autoFeedback = "Auto-rejected: the algorithm failed an execution smoke test against the real graph input format. Error: " + smokeError;
                    request.setFeedback(existing == null || existing.isBlank() ? autoFeedback : existing + " | " + autoFeedback);
                } else if (def.getVisualizationType() != null) {
                    // Validate output shape matches declared visualizationType
                    String shapeError = validateVisualizationShape(def);
                    if (shapeError != null) {
                        status = ApprovalStatus.REJECTED;
                        actionLabel = "rejected";
                        String existing = request.getFeedback();
                        String autoFeedback = "Auto-rejected: visualizationType '" + def.getVisualizationType() + "' declared but output shape mismatch. " + shapeError;
                        request.setFeedback(existing == null || existing.isBlank() ? autoFeedback : existing + " | " + autoFeedback);
                    } else {
                        status = ApprovalStatus.APPROVED;
                        actionLabel = "approved";
                    }
                } else {
                    status = ApprovalStatus.APPROVED;
                    actionLabel = "approved";
                }
            }
            case "REJECT" -> {
                status = ApprovalStatus.REJECTED;
                actionLabel = "rejected";
            }
            default -> {
                status = ApprovalStatus.PENDING_REVIEW;
                actionLabel = "changes requested";
            }
        }
        def.setStatus(status);
        def.setReviewFeedback(request.getFeedback());
        def.setQualityRating(request.getQualityRating());
        AlgorithmDefinitionDTO dto = toDto(algorithmDefinitionRepository.save(def));

        // Notify the algorithm submitter
        String type = switch (status) {
            case APPROVED -> "ALGORITHM_APPROVED";
            case REJECTED -> "ALGORITHM_REJECTED";
            default -> "ALGORITHM_CHANGES_REQUESTED";
        };
        notificationService.createNotification(
                def.getSubmittedBy(),
                type,
                "Algorithm " + actionLabel,
                "Your algorithm '" + def.getName() + "' has been " + actionLabel + "."
                        + (request.getFeedback() != null && !request.getFeedback().isBlank()
                            ? " Feedback: " + request.getFeedback() : ""),
                def.getId()
        );

        return dto;
    }


    /**
     * Runs the submitted code against a real-format serialized graph (the same JSON
     * shape the User-page executor feeds it) before approving, so "approved" implies
     * "runs on the User page". Sandbox-infrastructure failures (Docker unavailable /
     * image not built) are environment issues, not code issues, so they do not block.
     */
    private String smokeTestCode(AlgorithmDefinition def) {
        String source = def.getSourceCode();
        if (source == null || source.isBlank()) {
            source = def.getProcessingLogic();
        }
        if (source == null || source.isBlank()) {
            return "no implementation code provided";
        }
        Language lang = def.getLanguage() != null ? def.getLanguage() : Language.JAVA;
        CodeExecutionResult exec;
        try {
            exec = codeExecutionService.execute(lang, source, SMOKE_INPUT);
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "";
            if (msg.contains("Docker is not available") || msg.contains("not built")) {
                return null;
            }
            return "Smoke test execution failed: " + msg;
        }
        if (exec == null || exec.isSuccess()) {
            return null;
        }
        String stderr = exec.getStderr() == null ? "" : exec.getStderr().strip();
        if (stderr.contains("Docker is not available") || stderr.contains("not built")) {
            return null;
        }
        if (stderr.length() > 2000) {
            stderr = stderr.substring(0, 2000) + "...";
        }
        return stderr.isBlank() ? "sandbox execution failed (exit code " + exec.getExitCode() + ")" : stderr;
    }

    /**
     * Validate that the algorithm's JSON output shape matches the declared visualizationType.
     * Returns null if valid, or an error description on mismatch.
     */
    private String validateVisualizationShape(AlgorithmDefinition def) {
        String source = def.getSourceCode();
        if (source == null || source.isBlank()) {
            source = def.getProcessingLogic();
        }
        if (source == null || source.isBlank()) {
            return null; // no code to validate, smoke test already handles this
        }
        Language lang = def.getLanguage() != null ? def.getLanguage() : Language.JAVA;
        CodeExecutionResult exec;
        try {
            exec = codeExecutionService.execute(lang, source, SMOKE_INPUT);
        } catch (Exception e) {
            return null; // execution failures are already reported by the smoke test
        }
        if (exec == null || !exec.isSuccess()) {
            String stderr = exec == null ? "" : exec.getStderr() == null ? "" : exec.getStderr();
            if (stderr.contains("Docker is not available") || stderr.contains("not built")) {
                return null; // infra issue, not code issue
            }
            return null; // smoke test already catches execution failures
        }
        String stdout = exec.getStdout();
        if (stdout == null || stdout.isBlank()) {
            return null;
        }
        try {
            com.fasterxml.jackson.databind.JsonNode root = new ObjectMapper().readTree(stdout);
            return switch (def.getVisualizationType()) {
                case FINAL_PATH -> root.has("path") ? null : "Expected 'path' key (ordered array of node ids)";
                case FINAL_SUBGRAPH -> root.has("edges") ? null : "Expected 'edges' key (array of edge objects with from/to)";
                case TRAVERSAL_TRAIL -> (root.has("steps") || root.has("visited")) ? null : "Expected 'steps' or 'visited' ordered sequence";
                case VALUE_HEATMAP -> root.isObject() ? null : "Expected a node-to-score map (JSON object)";
                case COLORING_ASSIGNMENT -> (root.has("colors") || root.has("coloring")) ? null : "Expected 'colors' or 'coloring' key";
                case COMMUNITY_CLUSTER -> (root.has("clusters") || root.has("communities")) ? null : "Expected 'clusters' or 'communities' key";
                default -> null;
            };
        } catch (Exception e) {
            return "Could not parse output as JSON: " + e.getMessage();
        }
    }

    private static final String SMOKE_INPUT =
            "{\"vertices\":[\"A\",\"B\",\"C\"],"
            + "\"edges\":[{\"from\":\"A\",\"to\":\"B\",\"weight\":1.0},"
            + "{\"from\":\"B\",\"to\":\"C\",\"weight\":2.0}],"
            + "\"source\":\"A\",\"target\":\"C\"}";

    private AlgorithmDefinition toEntity(AlgorithmSubmitRequest request) {
        return AlgorithmDefinition.builder()
                .source(AlgorithmSource.CONTRIBUTED)
                .name(request.getName())
                .description(request.getDescription())
                .category(request.getCategory() == null ? null : request.getCategory().toUpperCase().replace(" ", "_"))
                .timeComplexity(request.getTimeComplexity())
                .spaceComplexity(request.getSpaceComplexity())
                .supportedGraphTypes(request.getSupportedGraphTypes())
                .inputParameters(request.getInputParameters())
                .processingLogic(request.getProcessingLogic())
                .sourceCode(null)
                .language(request.getLanguage())
                .testCases(request.getTestCases())
                .visualizationConfig(request.getVisualizationConfig())
                .visualizationType(request.getVisualizationType())
                .submittedBy(request.getSubmittedBy())
                .build();
    }

    AlgorithmDefinitionDTO toDto(AlgorithmDefinition def) {
        return AlgorithmDefinitionDTO.builder()
                .id(def.getId())
                .name(def.getName())
                .description(def.getDescription())
                .category(def.getCategory())
                .timeComplexity(def.getTimeComplexity())
                .spaceComplexity(def.getSpaceComplexity())
                .supportedGraphTypes(def.getSupportedGraphTypes())
                .inputParameters(def.getInputParameters())
                .processingLogic(def.getProcessingLogic())
                .sourceCode(def.getSourceCode())
                .language(def.getLanguage())
                .testCases(def.getTestCases())
                .visualizationConfig(def.getVisualizationConfig())
                .visualizationType(def.getVisualizationType())
                .status(def.getStatus().name())
                .submittedBy(def.getSubmittedBy())
                .reviewedBy(def.getReviewedBy())
                .reviewFeedback(def.getReviewFeedback())
                .qualityRating(def.getQualityRating())
                .createdAt(def.getCreatedAt())
                .updatedAt(def.getUpdatedAt())
                .build();
    }
}
