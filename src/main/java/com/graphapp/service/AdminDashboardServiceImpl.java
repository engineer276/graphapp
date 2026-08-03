package com.graphapp.service;

import com.graphapp.dto.AdminDashboardStats;
import com.graphapp.dto.TestCaseResult;
import com.graphapp.model.ActivityAction;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.model.TestCase;
import com.graphapp.repository.ActivityLogRepository;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.repository.GraphRepository;
import com.graphapp.repository.UserRepository;
import com.graphapp.service.execution.SandboxExecutionEngine;
import com.graphapp.util.ComparisonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final UserRepository userRepository;
    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;
    private final GraphRepository graphRepository;
    private final ActivityLogRepository activityLogRepository;
    private final SandboxExecutionEngine sandboxExecutionEngine;

    @Override
    public AdminDashboardStats getStats() {
        return AdminDashboardStats.builder()
                .totalUsers(userRepository.count())
                .totalLogins(activityLogRepository.countByAction(ActivityAction.USER_LOGIN))
                .pendingApprovals(algorithmDefinitionRepository.countByStatus(ApprovalStatus.PENDING_REVIEW))
                .activeAlgorithms(algorithmDefinitionRepository.countByStatus(ApprovalStatus.APPROVED))
                .totalGraphsGenerated(graphRepository.count())
                .recentActivity(recentActivity())
                .build();
    }

    @Override
    public List<Map<String, Object>> getAlgorithmSubmissionStats() {
        List<com.graphapp.model.AlgorithmDefinition> all =
                algorithmDefinitionRepository.findAllByOrderByCreatedAtDesc();
        Map<LocalDate, Long> byDay = all.stream()
                .collect(Collectors.groupingBy(
                        d -> d.getCreatedAt().toLocalDate(),
                        LinkedHashMap::new,
                        Collectors.counting()));
        return byDay.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("date", e.getKey().toString());
                    m.put("count", e.getValue());
                    return m;
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<TestCaseResult> runAlgorithmTests(Long id) {
        AlgorithmDefinition def = algorithmDefinitionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Algorithm definition not found: " + id));

        List<TestCase> testCases = def.getTestCases();
        if (testCases == null || testCases.isEmpty()) {
            return List.of();
        }

        String sourceCode = def.getSourceCode() != null ? def.getSourceCode() : def.getProcessingLogic();
        String language = def.getLanguage() != null ? def.getLanguage().name() : "JAVA";

        List<TestCaseResult> results = new ArrayList<>();
        for (int i = 0; i < testCases.size(); i++) {
            TestCase tc = testCases.get(i);
            String input = tc.getInput() != null ? tc.getInput() : "";
            String expected = tc.getExpectedOutput() != null ? tc.getExpectedOutput() : "";

            com.graphapp.service.execution.SandboxResult sandboxResult = sandboxExecutionEngine
                    .executeInSandbox(sourceCode, language, input);

            String actual = sandboxResult.getOutput() != null ? sandboxResult.getOutput().trim() : "";
            boolean passed = sandboxResult.isSuccess() && ComparisonUtils.matches(actual, expected);

            results.add(TestCaseResult.builder()
                    .testCaseIndex(i)
                    .passed(passed)
                    .actualOutput(actual)
                    .expectedOutput(expected)
                    .input(input)
                    .executionTimeMs(sandboxResult.getExecutionTimeMs())
                    .log(sandboxResult.isSuccess() ? "" : sandboxResult.getError())
                    .build());
        }

        return results;
    }

    private List<Map<String, Object>> recentActivity() {
        return algorithmDefinitionRepository.findTop5ByOrderByCreatedAtDesc().stream()
                .map(d -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", d.getId());
                    m.put("name", d.getName());
                    m.put("status", d.getStatus().name());
                    m.put("submittedBy", d.getSubmittedBy());
                    m.put("createdAt", d.getCreatedAt());
                    return m;
                })
                .collect(Collectors.toList());
    }
}
