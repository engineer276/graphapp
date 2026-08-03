package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;

public interface GraphColoringService {
    AlgorithmResult color(Long graphId);

    AlgorithmResult color(Long graphId, Integer m);
}
