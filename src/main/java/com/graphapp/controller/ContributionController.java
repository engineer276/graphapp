package com.graphapp.controller;

import com.graphapp.dto.AlgorithmDefinitionDTO;
import com.graphapp.dto.AlgorithmSubmitRequest;
import com.graphapp.model.Language;
import com.graphapp.model.Role;
import com.graphapp.repository.UserRepository;
import com.graphapp.service.AlgorithmContributionService;
import com.graphapp.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contributor/algorithms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CONTRIBUTOR')")
public class ContributionController {

    private final AlgorithmContributionService contributionService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    @PostMapping
    public ResponseEntity<AlgorithmDefinitionDTO> submit(@Valid @RequestBody AlgorithmSubmitRequest request) {
        AlgorithmDefinitionDTO dto = contributionService.submit(request);

        // Notify all admin users about the new submission
        userRepository.findByRole(Role.ADMIN).forEach(admin ->
            notificationService.createNotification(
                    admin.getId(),
                    "NEW_ALGORITHM_SUBMITTED",
                    "New Algorithm Submitted",
                    "A new algorithm '" + dto.getName() + "' has been submitted for review",
                    dto.getId()
            )
        );

        return ResponseEntity.ok(dto);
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

    @PutMapping("/{id}")
    public ResponseEntity<AlgorithmDefinitionDTO> update(
            @PathVariable Long id, @Valid @RequestBody AlgorithmSubmitRequest request) {
        return ResponseEntity.ok(contributionService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        contributionService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/run-tests")
    public ResponseEntity<Map<String, Object>> runTests(
            @PathVariable Long id, @RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Map<String, String>> testCases = (List<Map<String, String>>) body.get("testCases");
        String sourceCode = (String) body.get("sourceCode");
        String langStr = (String) body.get("language");
        Language language = langStr != null ? Language.valueOf(langStr.toUpperCase()) : null;
        return ResponseEntity.ok(contributionService.runTests(id, testCases, sourceCode, language));
    }
}
