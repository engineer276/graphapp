package com.graphapp.service;

import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.model.AlgorithmDefinition;
import com.graphapp.model.ApprovalStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AlgorithmContributionServiceImplTest {

    @Test
    void toDtoMapsSubmitterAndReviewerIds() {
        AlgorithmDefinition def = AlgorithmDefinition.builder()
                .id(42L)
                .name("Test")
                .status(ApprovalStatus.APPROVED)
                .submittedBy(5L)
                .reviewedBy(7L)
                .qualityRating(4)
                .reviewFeedback("ok")
                .createdAt(LocalDateTime.of(2026, 1, 1, 0, 0))
                .updatedAt(LocalDateTime.of(2026, 1, 2, 0, 0))
                .build();

        AlgorithmContributionServiceImpl service = new AlgorithmContributionServiceImpl(null);
        AlgorithmDefinitionDTO dto = service.toDto(def);

        assertEquals(42L, dto.getId());
        assertEquals("Test", dto.getName());
        assertEquals("APPROVED", dto.getStatus());
        assertEquals(5L, dto.getSubmittedBy());
        assertEquals(7L, dto.getReviewedBy());
        assertEquals(4, dto.getQualityRating());
    }
}
