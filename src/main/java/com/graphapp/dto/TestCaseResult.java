package com.graphapp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TestCaseResult {
    private int testCaseIndex;
    private boolean passed;
    private String actualOutput;
    private String expectedOutput;
    private String log;
    private String input;
    private long executionTimeMs;
}
