package com.graphapp.controller;

import com.graphapp.dto.*;
import com.graphapp.service.ClusteringService;
import com.graphapp.service.GraphService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user/graphs")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('USER','CONTRIBUTOR','ADMIN')")
@Tag(name = "Graph Management", description = "APIs for graph CRUD operations")
public class GraphController {

    private final GraphService graphService;
    private final ClusteringService clusteringService;

    @PostMapping("/generate")
    @Operation(summary = "Generate random graph", description = "Creates a new graph with random vertices and edges")
    public ResponseEntity<GraphDTO> generateGraph(@Valid @RequestBody GraphGenerationRequest request) {
        GraphDTO graph = graphService.generateGraph(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(graph);
    }

    @PostMapping("/preview")
    @Operation(summary = "Preview graph generation", description = "Generates a graph preview without saving to database")
    public ResponseEntity<GraphDTO> previewGraph(@Valid @RequestBody GraphGenerationRequest request) {
        GraphDTO graph = graphService.generatePreview(request);
        return ResponseEntity.ok(graph);
    }

    @PostMapping("/manual")
    @Operation(summary = "Create manual graph", description = "Creates a new graph with specified vertices and edges")
    public ResponseEntity<GraphDTO> createManualGraph(@Valid @RequestBody ManualGraphRequest request) {
        GraphDTO graph = graphService.createManualGraph(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(graph);
    }

    @GetMapping
    @Operation(summary = "Get all graphs", description = "Retrieves all graphs ordered by creation date")
    public ResponseEntity<List<GraphDTO>> getAllGraphs() {
        List<GraphDTO> graphs = graphService.getAllGraphs();
        return ResponseEntity.ok(graphs);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get graph by ID", description = "Retrieves a specific graph with all its vertices and edges")
    public ResponseEntity<GraphDTO> getGraph(@PathVariable Long id) {
        GraphDTO graph = graphService.getGraph(id);
        return ResponseEntity.ok(graph);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update graph", description = "Updates an existing graph")
    public ResponseEntity<GraphDTO> updateGraph(
            @PathVariable Long id,
            @Valid @RequestBody ManualGraphRequest request) {
        GraphDTO graph = graphService.updateGraph(id, request);
        return ResponseEntity.ok(graph);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete graph", description = "Deletes a graph and all its associated data")
    public ResponseEntity<Void> deleteGraph(@PathVariable Long id) {
        graphService.deleteGraph(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cluster")
    @Operation(summary = "Cluster graph nodes", description = "Groups nodes into clusters using agglomerative clustering")
    public ResponseEntity<ClusterResult> clusterGraph(@PathVariable Long id) {
        ClusterResult result = clusteringService.cluster(id);
        return ResponseEntity.ok(result);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> handleRuntimeException(RuntimeException ex) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage(),
                System.currentTimeMillis()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }
}

// Error Response DTO
record ErrorResponse(int status, String message, long timestamp) {}