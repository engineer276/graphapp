package com.graphapp.controller;

import com.graphapp.model.ApprovalStatus;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.repository.GraphRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
@CrossOrigin(origins = "${app.cors.allowed-origins}")
public class PublicController {

    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;
    private final GraphRepository graphRepository;

    @GetMapping("/stats")
    public Map<String, Long> stats() {
        return Map.of(
                "totalAlgorithms", algorithmDefinitionRepository.countByStatus(ApprovalStatus.APPROVED),
                "totalGraphs", graphRepository.count()
        );
    }
}
