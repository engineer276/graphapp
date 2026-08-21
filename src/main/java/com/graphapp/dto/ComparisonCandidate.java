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
public class ComparisonCandidate {

    private String slug;
    private Long algorithmId;
    private String name;
    private String source;
    private String category;
    private String timeComplexity;
    private String spaceComplexity;
    private List<String> supportedGraphTypes;
}