package com.graphapp.service.execution;

import com.graphapp.dto.CodeExecutionResult;
import com.graphapp.dto.TestCaseResult;
import com.graphapp.dto.TestCaseRunResult;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.Language;
import com.graphapp.model.TestCase;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TestCaseRunner {

    private final CodeExecutionService codeExecutionService;

    public TestCaseRunner(CodeExecutionService codeExecutionService) {
        this.codeExecutionService = codeExecutionService;
    }

    /**
     * Run all test cases for a contributed algorithm definition.
     */
    public TestCaseRunResult runTests(AlgorithmDefinition definition, List<TestCase> testCases) {
        List<TestCaseResult> results = new ArrayList<>();
        boolean allPassed = true;

        if (testCases == null || testCases.isEmpty()) {
            return TestCaseRunResult.builder()
                    .results(results)
                    .allPassed(true)
                    .build();
        }

        Language language = definition.getLanguage() != null ? definition.getLanguage() : Language.JAVA;

        for (int i = 0; i < testCases.size(); i++) {
            TestCase testCase = testCases.get(i);
            CodeExecutionResult exec = codeExecutionService.execute(
                    language, definition.getSourceCode(), testCase.getInput());

            String actual = exec.getStdout();
            String expected = testCase.getExpectedOutput();
            boolean passed = exec.isSuccess() && matches(actual, expected);

            if (!passed) {
                allPassed = false;
            }

            results.add(TestCaseResult.builder()
                    .testCaseIndex(i)
                    .passed(passed)
                    .actualOutput(actual)
                    .expectedOutput(expected)
                    .log(exec.isSuccess() ? "" : exec.getStderr())
                    .build());
        }

        return TestCaseRunResult.builder()
                .results(results)
                .allPassed(allPassed)
                .build();
    }

    private boolean matches(String actual, String expected) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode actualNode = mapper.readTree(actual);
            JsonNode expectedNode = mapper.readTree(expected);
            return actualNode.equals(expectedNode);
        } catch (Exception e) {
            return normalize(actual).equals(normalize(expected));
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }
}
