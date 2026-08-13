package com.graphapp.service;

import com.graphapp.dto.*;
import com.graphapp.model.Edge;
import com.graphapp.model.Graph;
import com.graphapp.model.Vertex;
import com.graphapp.repository.*;
import com.graphapp.util.GraphGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class GraphService {

    private final GraphRepository graphRepository;
    private final VertexRepository vertexRepository;
    private final EdgeRepository edgeRepository;
    private final GraphGenerator graphGenerator;
    private final com.graphapp.service.AuthService authService;

    private Long currentUserId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return authService.userIdFromEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));
    }

    /**
     * Generate a random graph
     */
    @Transactional
    public GraphDTO generateGraph(GraphGenerationRequest request) {
        log.info("Generating graph: {}", request.getName());

        if (Boolean.TRUE.equals(request.getConstraintProgramming())) {
            return generateConstraintGraph(request);
        }

        // Check for duplicate name
        List<Graph> existingGraphs = graphRepository.findByNameContainingIgnoreCase(request.getName());
        for (Graph existing : existingGraphs) {
            if (existing.getName().equalsIgnoreCase(request.getName())) {
                throw new RuntimeException("A graph with name '" + request.getName() + "' already exists. Please choose a different name.");
            }
        }

        Graph graph = graphGenerator.generate(request);
        graph.setUserId(currentUserId());
        graph = graphRepository.save(graph);

        log.info("Generated graph with {} vertices and {} edges",
                graph.getVertexCount(), graph.getEdgeCount());

        return toDTO(graph);
    }

    @Transactional
    public GraphDTO generateConstraintGraph(GraphGenerationRequest request) {
        int variableCount = request.getVertexCount() > 0 ? request.getVertexCount() : 10;
        List<String> constraintTypes = request.getConstraintTypes() != null
                ? request.getConstraintTypes()
                : List.of("all-diff", "less-than", "greater-than");

        Graph graph = graphGenerator.generateConstraintGraph(variableCount, constraintTypes);
        graph.setUserId(currentUserId());
        graph = graphRepository.save(graph);
        return toDTO(graph);
    }

    /**
     * Generate a preview graph without saving to DB
     */
    public GraphDTO generatePreview(GraphGenerationRequest request) {
        log.info("Generating preview graph with {} vertices and {} edges",
                request.getVertexCount(), request.getEdgeCount());
        Graph graph = graphGenerator.generate(request);
        return toDTO(graph);
    }

    /**
     * Create graph manually
     */
    @Transactional
    public GraphDTO createManualGraph(ManualGraphRequest request) {
        log.info("Creating manual graph: {}", request.getName());

        // Check for duplicate name
        List<Graph> existingGraphs = graphRepository.findByNameContainingIgnoreCase(request.getName());
        for (Graph existing : existingGraphs) {
            if (existing.getName().equalsIgnoreCase(request.getName())) {
                throw new RuntimeException("A graph with name '" + request.getName() + "' already exists. Please choose a different name.");
            }
        }

        Graph graph = Graph.builder()
                .name(request.getName())
                .type(request.getType())
                .weighted(request.isWeighted())
                .userId(currentUserId())
                .vertices(new ArrayList<>())
                .edges(new ArrayList<>())
                .build();

        // Save graph first to get ID
        graph = graphRepository.save(graph);

        // Create vertices
        for (VertexDTO vDto : request.getVertices()) {
            Vertex vertex = Vertex.builder()
                    .graph(graph)
                    .label(vDto.getLabel())
                    .positionX(vDto.getPositionX())
                    .positionY(vDto.getPositionY())
                    .build();
            graph.getVertices().add(vertex);
        }

        // Save vertices
        graph = graphRepository.save(graph);

        // Create edges
        for (EdgeDTO eDto : request.getEdges()) {
            Vertex source = findVertexByLabel(graph, eDto.getSource());
            Vertex target = findVertexByLabel(graph, eDto.getTarget());

            if (source != null && target != null) {
                Edge edge = Edge.builder()
                        .graph(graph)
                        .source(source)
                        .target(target)
                        .weight(eDto.getWeight() != null ? eDto.getWeight() : 1.0)
                        .build();
                graph.getEdges().add(edge);
            }
        }

        graph = graphRepository.save(graph);

        log.info("Created manual graph with {} vertices and {} edges",
                graph.getVertexCount(), graph.getEdgeCount());

        return toDTO(graph);
    }

    /**
     * Get graph by ID
     */
    @Transactional(readOnly = true)
    public GraphDTO getGraph(Long id) {
        Graph graph = graphRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Graph not found with id: " + id));
        assertOwner(graph);
        return toDTO(graph);
    }

    /**
     * Get all graphs owned by the current user
     */
    @Transactional(readOnly = true)
    public List<GraphDTO> getAllGraphs() {
        Long userId = currentUserId();
        List<Graph> graphs = graphRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<GraphDTO> result = new ArrayList<>();
        for (Graph graph : graphs) {
            result.add(toDTO(graph));
        }
        return result;
    }

    /**
     * Update graph
     */
    @Transactional
    public GraphDTO updateGraph(Long id, ManualGraphRequest request) {
        Graph graph = graphRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Graph not found with id: " + id));
        assertOwner(graph);

        graph.setName(request.getName());
        graph.setType(request.getType());
        graph.setWeighted(request.isWeighted());

        // Clear existing vertices and edges
        graph.getVertices().clear();
        graph.getEdges().clear();

        // Add new vertices
        for (VertexDTO vDto : request.getVertices()) {
            Vertex vertex = Vertex.builder()
                    .graph(graph)
                    .label(vDto.getLabel())
                    .positionX(vDto.getPositionX())
                    .positionY(vDto.getPositionY())
                    .build();
            graph.getVertices().add(vertex);
        }

        graph = graphRepository.save(graph);

        // Add new edges
        for (EdgeDTO eDto : request.getEdges()) {
            Vertex source = findVertexByLabel(graph, eDto.getSource());
            Vertex target = findVertexByLabel(graph, eDto.getTarget());

            if (source != null && target != null) {
                Edge edge = Edge.builder()
                        .graph(graph)
                        .source(source)
                        .target(target)
                        .weight(eDto.getWeight() != null ? eDto.getWeight() : 1.0)
                        .build();
                graph.getEdges().add(edge);
            }
        }

        graph = graphRepository.save(graph);

        return toDTO(graph);
    }

    /**
     * Delete graph
     */
    @Transactional
    public void deleteGraph(Long id) {
        Graph graph = graphRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Graph not found with id: " + id));
        assertOwner(graph);
        graphRepository.deleteById(id);
        log.info("Deleted graph with id: {}", id);
    }

    /**
     * Ensure the current user owns the graph
     */
    private void assertOwner(Graph graph) {
        Long userId = currentUserId();
        if (graph.getUserId() != null && !graph.getUserId().equals(userId)) {
            throw new RuntimeException("You do not have access to graph with id: " + graph.getId());
        }
    }

    /**
     * Find vertex by label in graph
     */
    private Vertex findVertexByLabel(Graph graph, String label) {
        for (Vertex vertex : graph.getVertices()) {
            if (vertex.getLabel().equals(label)) {
                return vertex;
            }
        }
        return null;
    }

    /**
     * Convert entity to DTO
     */
    private GraphDTO toDTO(Graph graph) {
        List<VertexDTO> vertexDTOs = new ArrayList<>();
        for (Vertex v : graph.getVertices()) {
            vertexDTOs.add(VertexDTO.builder()
                    .id(v.getId())
                    .label(v.getLabel())
                    .positionX(v.getPositionX())
                    .positionY(v.getPositionY())
                    .build());
        }

        List<EdgeDTO> edgeDTOs = new ArrayList<>();
        for (Edge e : graph.getEdges()) {
            edgeDTOs.add(EdgeDTO.builder()
                    .id(e.getId())
                    .source(e.getSource().getLabel())
                    .target(e.getTarget().getLabel())
                    .weight(e.getWeight())
                    .build());
        }

        return GraphDTO.builder()
                .id(graph.getId())
                .name(graph.getName())
                .type(graph.getType())
                .weighted(graph.isWeighted())
                .vertexCount(graph.getVertexCount())
                .edgeCount(graph.getEdgeCount())
                .vertices(vertexDTOs)
                .edges(edgeDTOs)
                .createdAt(graph.getCreatedAt() != null ?
                        graph.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : null)
                .build();
    }
}