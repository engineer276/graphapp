package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;

public interface LouvainCommunityService {
    AlgorithmResult detect(Long graphId);
}
