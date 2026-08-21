package com.graphapp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComparisonResult {
    private List<AlgorithmResult> results;
    private Map<String, Object> summary;
    private String recommendation;
    private List<ComparisonEntry> entries;
}