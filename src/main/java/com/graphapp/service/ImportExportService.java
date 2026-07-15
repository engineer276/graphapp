package com.graphapp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.graphapp.dto.GraphDTO;
import com.graphapp.dto.ImportFormat;
import com.graphapp.dto.ImportRequest;
import com.graphapp.dto.ManualGraphRequest;
import com.graphapp.dto.VertexDTO;
import com.graphapp.dto.EdgeDTO;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportExportService {

    private final GraphService graphService;
    private final ObjectMapper objectMapper;

    /**
     * Import graph from JSON
     */
    public GraphDTO importFromJson(ImportRequest request) {
        try {
            // Parse JSON to Map first for flexible handling
            @SuppressWarnings("unchecked")
            Map<String, Object> jsonData = objectMapper.readValue(request.getData(), Map.class);

            // Extract type
            String typeStr = (String) jsonData.get("type");
            com.graphapp.model.GraphType graphType = typeStr != null ?
                    com.graphapp.model.GraphType.valueOf(typeStr) :
                    com.graphapp.model.GraphType.UNDIRECTED;

            // Extract weighted
            Boolean weighted = (Boolean) jsonData.get("weighted");
            if (weighted == null) weighted = false;

            // Extract vertices
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> verticesData = (List<Map<String, Object>>) jsonData.get("vertices");
            List<VertexDTO> vertices = new ArrayList<>();

            for (Map<String, Object> vData : verticesData) {
                Double posX = vData.get("positionX") != null ?
                        ((Number) vData.get("positionX")).doubleValue() : 0.0;
                Double posY = vData.get("positionY") != null ?
                        ((Number) vData.get("positionY")).doubleValue() : 0.0;

                vertices.add(VertexDTO.builder()
                        .label((String) vData.get("label"))
                        .positionX(posX)
                        .positionY(posY)
                        .build());
            }

            // Extract edges
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> edgesData = (List<Map<String, Object>>) jsonData.get("edges");
            List<EdgeDTO> edges = new ArrayList<>();

            for (Map<String, Object> eData : edgesData) {
                Double weight = eData.get("weight") != null ?
                        ((Number) eData.get("weight")).doubleValue() : 1.0;

                edges.add(EdgeDTO.builder()
                        .source((String) eData.get("source"))
                        .target((String) eData.get("target"))
                        .weight(weight)
                        .build());
            }

            ManualGraphRequest manualRequest = ManualGraphRequest.builder()
                    .name(request.getName())
                    .type(graphType)
                    .weighted(weighted)
                    .vertices(vertices)
                    .edges(edges)
                    .build();

            return graphService.createManualGraph(manualRequest);

        } catch (Exception e) {
            log.error("Error importing from JSON", e);
            throw new RuntimeException("Failed to import from JSON: " + e.getMessage());
        }
    }

    /**
     * Import graph from CSV (adjacency matrix)
     */
    public GraphDTO importFromCsvMatrix(ImportRequest request) {
        try {
            CSVReader reader = new CSVReader(new StringReader(request.getData()));
            List<String[]> rows = reader.readAll();
            reader.close();

            if (rows.isEmpty()) {
                throw new RuntimeException("CSV data is empty");
            }

            // First row contains vertex labels
            String[] labels = rows.get(0);
            int n = labels.length - 1; // Exclude first empty cell

            List<VertexDTO> vertices = new ArrayList<>();
            List<EdgeDTO> edges = new ArrayList<>();

            // Create vertices with grid layout
            for (int i = 1; i <= n; i++) {
                int col = (i - 1) % 5;
                int row = (i - 1) / 5;
                vertices.add(VertexDTO.builder()
                        .label(labels[i])
                        .positionX(100.0 + col * 150.0)
                        .positionY(100.0 + row * 150.0)
                        .build());
            }

            // Parse adjacency matrix
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                String sourceLabel = row[0];

                for (int j = 1; j < row.length && j < labels.length; j++) {
                    String cell = row[j].trim();
                    if (!cell.isEmpty() && !cell.equals("0") && !cell.equals("0.0")) {
                        try {
                            double weight = Double.parseDouble(cell);
                            edges.add(EdgeDTO.builder()
                                    .source(sourceLabel)
                                    .target(labels[j])
                                    .weight(weight)
                                    .build());
                        } catch (NumberFormatException e) {
                            log.warn("Invalid weight value: {}", cell);
                        }
                    }
                }
            }

            ManualGraphRequest manualRequest = ManualGraphRequest.builder()
                    .name(request.getName())
                    .type(com.graphapp.model.GraphType.UNDIRECTED)
                    .weighted(true)
                    .vertices(vertices)
                    .edges(edges)
                    .build();

            return graphService.createManualGraph(manualRequest);

        } catch (Exception e) {
            log.error("Error importing from CSV matrix", e);
            throw new RuntimeException("Failed to import from CSV: " + e.getMessage());
        }
    }

    /**
     * Import graph from CSV (edge list)
     */
    public GraphDTO importFromCsvEdgeList(ImportRequest request) {
        try {
            CSVReader reader = new CSVReader(new StringReader(request.getData()));
            List<String[]> rows = reader.readAll();
            reader.close();

            Set<String> vertexLabels = new HashSet<>();
            List<EdgeDTO> edges = new ArrayList<>();

            // Skip header if exists
            int startRow = 0;
            if (!rows.isEmpty() && rows.get(0)[0].equalsIgnoreCase("source")) {
                startRow = 1;
            }

            for (int i = startRow; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length >= 2) {
                    String source = row[0].trim();
                    String target = row[1].trim();
                    double weight = 1.0;

                    if (row.length >= 3 && !row[2].trim().isEmpty()) {
                        try {
                            weight = Double.parseDouble(row[2].trim());
                        } catch (NumberFormatException e) {
                            log.warn("Invalid weight value, using 1.0: {}", row[2]);
                        }
                    }

                    vertexLabels.add(source);
                    vertexLabels.add(target);

                    edges.add(EdgeDTO.builder()
                            .source(source)
                            .target(target)
                            .weight(weight)
                            .build());
                }
            }

            List<VertexDTO> vertices = new ArrayList<>();
            List<String> sortedLabels = new ArrayList<>(vertexLabels);
            Collections.sort(sortedLabels);

            // Create vertices with grid layout
            for (int i = 0; i < sortedLabels.size(); i++) {
                int col = i % 5;
                int row = i / 5;
                vertices.add(VertexDTO.builder()
                        .label(sortedLabels.get(i))
                        .positionX(100.0 + col * 150.0)
                        .positionY(100.0 + row * 150.0)
                        .build());
            }

            ManualGraphRequest manualRequest = ManualGraphRequest.builder()
                    .name(request.getName())
                    .type(com.graphapp.model.GraphType.UNDIRECTED)
                    .weighted(true)
                    .vertices(vertices)
                    .edges(edges)
                    .build();

            return graphService.createManualGraph(manualRequest);

        } catch (Exception e) {
            log.error("Error importing from CSV edge list", e);
            throw new RuntimeException("Failed to import from CSV: " + e.getMessage());
        }
    }

    /**
     * Export graph to JSON
     */
    public String exportToJson(Long graphId) {
        try {
            GraphDTO graph = graphService.getGraph(graphId);

            // Create export format matching import format
            Map<String, Object> exportData = new HashMap<>();
            exportData.put("type", graph.getType().toString());
            exportData.put("weighted", graph.isWeighted());

            // Format vertices for export
            List<Map<String, Object>> vertices = new ArrayList<>();
            for (VertexDTO v : graph.getVertices()) {
                Map<String, Object> vertex = new HashMap<>();
                vertex.put("label", v.getLabel());
                vertex.put("positionX", v.getPositionX() != null ? v.getPositionX() : 0.0);
                vertex.put("positionY", v.getPositionY() != null ? v.getPositionY() : 0.0);
                vertices.add(vertex);
            }
            exportData.put("vertices", vertices);

            // Format edges for export
            List<Map<String, Object>> edges = new ArrayList<>();
            for (EdgeDTO e : graph.getEdges()) {
                Map<String, Object> edge = new HashMap<>();
                edge.put("source", e.getSource());
                edge.put("target", e.getTarget());
                edge.put("weight", e.getWeight());
                edges.add(edge);
            }
            exportData.put("edges", edges);

            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(exportData);

        } catch (Exception e) {
            log.error("Error exporting to JSON", e);
            throw new RuntimeException("Failed to export to JSON: " + e.getMessage());
        }
    }

    /**
     * Export graph to CSV (adjacency matrix)
     */
    public String exportToCsvMatrix(Long graphId) {
        try {
            GraphDTO graph = graphService.getGraph(graphId);
            StringWriter stringWriter = new StringWriter();
            CSVWriter csvWriter = new CSVWriter(stringWriter);

            // Convert vertices to sorted list of labels
            List<String> labels = new ArrayList<>();
            for (VertexDTO vertex : graph.getVertices()) {
                labels.add(vertex.getLabel());
            }
            Collections.sort(labels);

            int n = labels.size();
            double[][] matrix = new double[n][n];

            // Build adjacency matrix
            for (EdgeDTO edge : graph.getEdges()) {
                int i = labels.indexOf(edge.getSource());
                int j = labels.indexOf(edge.getTarget());
                if (i >= 0 && j >= 0) {
                    matrix[i][j] = edge.getWeight();

                    // Check if undirected using our domain GraphType
                    if (graph.getType() == com.graphapp.model.GraphType.UNDIRECTED) {
                        matrix[j][i] = edge.getWeight();
                    }
                }
            }

            // Write header
            String[] header = new String[n + 1];
            header[0] = "";
            for (int i = 0; i < n; i++) {
                header[i + 1] = labels.get(i);
            }
            csvWriter.writeNext(header);

            // Write matrix
            for (int i = 0; i < n; i++) {
                String[] row = new String[n + 1];
                row[0] = labels.get(i);
                for (int j = 0; j < n; j++) {
                    row[j + 1] = String.valueOf(matrix[i][j]);
                }
                csvWriter.writeNext(row);
            }

            csvWriter.close();
            return stringWriter.toString();

        } catch (Exception e) {
            log.error("Error exporting to CSV matrix", e);
            throw new RuntimeException("Failed to export to CSV: " + e.getMessage());
        }
    }

    /**
     * Export graph to CSV (edge list)
     */
    public String exportToCsvEdgeList(Long graphId) {
        try {
            GraphDTO graph = graphService.getGraph(graphId);
            StringWriter stringWriter = new StringWriter();
            CSVWriter csvWriter = new CSVWriter(stringWriter);

            // Write header
            csvWriter.writeNext(new String[]{"source", "target", "weight"});

            // Write edges
            for (EdgeDTO edge : graph.getEdges()) {
                csvWriter.writeNext(new String[]{
                        edge.getSource(),
                        edge.getTarget(),
                        String.valueOf(edge.getWeight())
                });
            }

            csvWriter.close();
            return stringWriter.toString();

        } catch (Exception e) {
            log.error("Error exporting to CSV edge list", e);
            throw new RuntimeException("Failed to export to CSV: " + e.getMessage());
        }
    }
}

/**
 * DTO for importing graph data
 * Separate class to avoid import conflicts
 */
@lombok.Data
@lombok.NoArgsConstructor
@lombok.AllArgsConstructor
class GraphImportDTO {
    private com.graphapp.model.GraphType type;
    private boolean weighted;
    private List<VertexDTO> vertices;
    private List<EdgeDTO> edges;
}