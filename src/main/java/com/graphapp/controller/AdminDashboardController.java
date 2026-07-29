package com.graphapp.controller;

import com.graphapp.dto.AdminDashboardStats;
import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.dto.ReviewRequest;
import com.graphapp.dto.TestCaseResult;
import com.graphapp.model.ApprovalStatus;
import com.graphapp.service.AdminDashboardService;
import com.graphapp.service.AlgorithmContributionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;
    private final AlgorithmContributionService contributionService;

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardStats> dashboard() {
        return ResponseEntity.ok(dashboardService.getStats());
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminDashboardStats> stats() {
        return ResponseEntity.ok(dashboardService.getStats());
    }

    @GetMapping("/stats/algorithm-submissions")
    public ResponseEntity<List<Map<String, Object>>> algorithmSubmissions() {
        return ResponseEntity.ok(dashboardService.getAlgorithmSubmissionStats());
    }

    @GetMapping("/approvals")
    public ResponseEntity<Page<AlgorithmDefinitionDTO>> listApprovals(
            @RequestParam(required = false) String status, Pageable pageable) {
        ApprovalStatus s = (status == null || status.isBlank())
                ? ApprovalStatus.PENDING_REVIEW
                : ApprovalStatus.valueOf(status.toUpperCase());
        return ResponseEntity.ok(contributionService.listByStatus(s, pageable));
    }

    @GetMapping("/approvals/{id}")
    public ResponseEntity<AlgorithmDefinitionDTO> getApproval(@PathVariable Long id) {
        return ResponseEntity.ok(contributionService.getDetail(id));
    }

    @PostMapping("/approvals/{id}/review")
    public ResponseEntity<AlgorithmDefinitionDTO> review(
            @PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(contributionService.review(id, request));
    }

    @PostMapping("/approvals/{id}/run-tests")
    public ResponseEntity<List<TestCaseResult>> runTests(@PathVariable Long id) {
        return ResponseEntity.ok(dashboardService.runAlgorithmTests(id));
    }
}
