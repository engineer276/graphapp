package com.graphapp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CodeExecutionResult {
    private String stdout;
    private String stderr;
    private int exitCode;
    private boolean timedOut;
    private boolean success;
}
