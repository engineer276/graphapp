package com.graphapp.service;

import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.dto.AlgorithmSubmitRequest;
import com.graphapp.dto.ReviewRequest;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AlgorithmContributionServiceImpl implements AlgorithmContributionService {

    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;

    @Override
    public AlgorithmDefinitionDTO submit(AlgorithmSubmitRequest request) {
        AlgorithmDefinition def = toEntity(request);
        def.setStatus(ApprovalStatus.PENDING_REVIEW);
        return toDto(algorithmDefinitionRepository.save(def));
    }

    @Override
    public AlgorithmDefinitionDTO saveDraft(AlgorithmSubmitRequest request) {
        AlgorithmDefinition def = toEntity(request);
        def.setStatus(ApprovalStatus.DRAFT);
        return toDto(algorithmDefinitionRepository.save(def));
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
        return algorithmDefinitionRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public AlgorithmDefinitionDTO getDetail(Long id) {        AlgorithmDefinition def = algorithmDefinitionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Algorithm definition not found: " + id));
        return toDto(def);
    }

    @Override
    public AlgorithmDefinitionDTO update(Long id, AlgorithmSubmitRequest request) {
        AlgorithmDefinition def = algorithmDefinitionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Algorithm definition not found: " + id));
        def.setName(request.getName());
        def.setDescription(request.getDescription());
        def.setCategory(request.getCategory());
        def.setTimeComplexity(request.getTimeComplexity());
        def.setSpaceComplexity(request.getSpaceComplexity());
        def.setSupportedGraphTypes(request.getSupportedGraphTypes());
        def.setInputParameters(request.getInputParameters());
        def.setProcessingLogic(request.getProcessingLogic());
        def.setVisualizationConfig(request.getVisualizationConfig());
        def.setSubmittedBy(request.getSubmittedBy());
        return toDto(algorithmDefinitionRepository.save(def));
    }

    @Override
    public void delete(Long id) {
        if (!algorithmDefinitionRepository.existsById(id)) {
            throw new RuntimeException("Algorithm definition not found: " + id);
        }
        algorithmDefinitionRepository.deleteById(id);
    }

    @Override
    public Map<String, Object> runTests(Long id, List<Map<String, String>> testCases) {
        getDetail(id);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("allPassed", false);
        result.put(
            "message",
            "Test execution requires the Docker sandbox (Phase 2) and is not available yet.");
        result.put("results", List.of());
        return result;
    }

    @Override
    public AlgorithmDefinitionDTO review(Long id, ReviewRequest request) {
        AlgorithmDefinition def = algorithmDefinitionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Algorithm definition not found: " + id));

        ApprovalStatus status;
        switch (request.getAction() == null ? "" : request.getAction().toUpperCase()) {
            case "APPROVE" -> status = ApprovalStatus.APPROVED;
            case "REJECT" -> status = ApprovalStatus.REJECTED;
            default -> status = ApprovalStatus.PENDING_REVIEW;
        }
        def.setStatus(status);
        def.setReviewFeedback(request.getFeedback());
        def.setQualityRating(request.getQualityRating());
        return toDto(algorithmDefinitionRepository.save(def));
    }

    private AlgorithmDefinition toEntity(AlgorithmSubmitRequest request) {
        return AlgorithmDefinition.builder()
                .name(request.getName())
                .description(request.getDescription())
                .category(request.getCategory())
                .timeComplexity(request.getTimeComplexity())
                .spaceComplexity(request.getSpaceComplexity())
                .supportedGraphTypes(request.getSupportedGraphTypes())
                .inputParameters(request.getInputParameters())
                .processingLogic(request.getProcessingLogic())
                .visualizationConfig(request.getVisualizationConfig())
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
                .visualizationConfig(def.getVisualizationConfig())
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
