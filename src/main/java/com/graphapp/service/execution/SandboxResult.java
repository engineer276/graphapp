package com.graphapp.service.execution;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SandboxResult {
    private String output;
    private long executionTimeMs;
    private boolean success;
    private String error;
}
