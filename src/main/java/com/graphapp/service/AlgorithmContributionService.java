package com.graphapp.service;

import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.dto.AlgorithmSubmitRequest;
import com.graphapp.dto.ReviewRequest;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.model.Language;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface AlgorithmContributionService {
    AlgorithmDefinitionDTO submit(AlgorithmSubmitRequest request);

    AlgorithmDefinitionDTO saveDraft(AlgorithmSubmitRequest request);

    Page<AlgorithmDefinitionDTO> listByStatus(ApprovalStatus status, Pageable pageable);

    Page<AlgorithmDefinitionDTO> listPending(Pageable pageable);

    List<AlgorithmDefinitionDTO> listMine();

    AlgorithmDefinitionDTO getDetail(Long id);

    AlgorithmDefinitionDTO update(Long id, AlgorithmSubmitRequest request);

    void delete(Long id);

    Map<String, Object> runTests(Long id, List<Map<String, String>> testCases, String sourceCode, Language language);

    AlgorithmDefinitionDTO review(Long id, ReviewRequest request);
}
