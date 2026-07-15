package com.graphapp.service;

import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.dto.AlgorithmSubmitRequest;
import com.graphapp.dto.ReviewRequest;
import com.graphapp.model.ApprovalStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface AlgorithmContributionService {
    AlgorithmDefinitionDTO submit(AlgorithmSubmitRequest request);

    AlgorithmDefinitionDTO saveDraft(AlgorithmSubmitRequest request);

    Page<AlgorithmDefinitionDTO> listByStatus(ApprovalStatus status, Pageable pageable);

    Page<AlgorithmDefinitionDTO> listPending(Pageable pageable);

    List<AlgorithmDefinitionDTO> listMine();

    AlgorithmDefinitionDTO getDetail(Long id);

    AlgorithmDefinitionDTO review(Long id, ReviewRequest request);
}
