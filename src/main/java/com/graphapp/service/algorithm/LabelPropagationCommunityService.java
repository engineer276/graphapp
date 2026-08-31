package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;

public interface LabelPropagationCommunityService {
    AlgorithmResult detect(Long graphId);
}
