package com.graphapp.controller;

import com.graphapp.dto.ImportRequest;
import com.graphapp.dto.GraphDTO;
import com.graphapp.service.ImportExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user/graphs")
@RequiredArgsConstructor
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@PreAuthorize("hasRole('USER')")
@Tag(name = "Import/Export", description = "APIs for importing and exporting graphs")
public class ExportController {

    private final ImportExportService importExportService;

    // ============== Import ==============

    @PostMapping("/import")
    @Operation(summary = "Import graph", description = "Import graph from various formats")
    public ResponseEntity<GraphDTO> importGraph(@Valid @RequestBody ImportRequest request) {
        GraphDTO graph = switch (request.getFormat()) {
            case JSON -> importExportService.importFromJson(request);
            case CSV_ADJACENCY_MATRIX -> importExportService.importFromCsvMatrix(request);
            case CSV_EDGE_LIST -> importExportService.importFromCsvEdgeList(request);
        };

        return ResponseEntity.ok(graph);
    }

    // ============== Export ==============

    @GetMapping("/{id}/export/json")
    @Operation(summary = "Export to JSON", description = "Export graph as JSON")
    public ResponseEntity<String> exportJson(@PathVariable Long id) {
        String json = importExportService.exportToJson(id);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=graph_" + id + ".json")
                .contentType(MediaType.APPLICATION_JSON)
                .body(json);
    }

    @GetMapping("/{id}/export/csv/matrix")
    @Operation(summary = "Export to CSV Matrix", description = "Export graph as CSV adjacency matrix")
    public ResponseEntity<String> exportCsvMatrix(@PathVariable Long id) {
        String csv = importExportService.exportToCsvMatrix(id);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=graph_" + id + "_matrix.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/{id}/export/csv/edgelist")
    @Operation(summary = "Export to CSV Edge List", description = "Export graph as CSV edge list")
    public ResponseEntity<String> exportCsvEdgeList(@PathVariable Long id) {
        String csv = importExportService.exportToCsvEdgeList(id);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=graph_" + id + "_edges.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}