package com.graphapp.controller;

import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.dto.AlgorithmSubmitRequest;
import com.graphapp.service.AlgorithmContributionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contributor/algorithms")
@RequiredArgsConstructor
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@PreAuthorize("hasRole('CONTRIBUTOR')")
public class ContributionController {

    private final AlgorithmContributionService contributionService;

    @PostMapping
    public ResponseEntity<AlgorithmDefinitionDTO> submit(@Valid @RequestBody AlgorithmSubmitRequest request) {
        return ResponseEntity.ok(contributionService.submit(request));
    }

    @PostMapping("/draft")
    public ResponseEntity<AlgorithmDefinitionDTO> saveDraft(@Valid @RequestBody AlgorithmSubmitRequest request) {
        return ResponseEntity.ok(contributionService.saveDraft(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlgorithmDefinitionDTO> getDetail(@PathVariable Long id) {
        return ResponseEntity.ok(contributionService.getDetail(id));
    }

    @GetMapping
    public ResponseEntity<?> listMine() {
        return ResponseEntity.ok(contributionService.listMine());
    }
}
