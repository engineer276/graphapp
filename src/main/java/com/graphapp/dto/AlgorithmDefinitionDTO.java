package com.graphapp.dto;

import com.graphapp.model.InputParameter;
import com.graphapp.model.Language;
import com.graphapp.model.TestCase;
import com.graphapp.model.VisualizationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlgorithmDefinitionDTO {
    private Long id;
    private String name;
    private String description;
    private String category;
    private String timeComplexity;
    private String spaceComplexity;
    private List<String> supportedGraphTypes;
    private List<InputParameter> inputParameters;
    private String processingLogic;
    private String sourceCode;
    private Language language;
    private List<TestCase> testCases;
    private Map<String, Object> visualizationConfig;
    private VisualizationType visualizationType;
    private String status;
    private Long submittedBy;
    private Long reviewedBy;
    private String reviewFeedback;
    private Integer qualityRating;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
