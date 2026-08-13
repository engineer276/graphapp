package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.Graph;
import com.graphapp.model.Vertex;
import com.graphapp.model.Edge;
import com.graphapp.repository.GraphRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class CPSolverService {

    private final GraphRepository graphRepository;

    public CPSolverService(GraphRepository graphRepository) {
        this.graphRepository = graphRepository;
    }

    public AlgorithmResult solve(Long graphId, Map<String, Object> params) {
        Graph graph = graphRepository.findById(graphId)
                .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));
        List<Vertex> vertices = graph.getVertices();
        List<Edge> edges = graph.getEdges();

        Map<Long, List<Integer>> domains = new LinkedHashMap<>();
        for (Vertex v : vertices) {
            List<Integer> domain = new ArrayList<>();
            if (v.getConstraintData() != null && v.getConstraintData().containsKey("domain")) {
                @SuppressWarnings("unchecked")
                List<Number> rawDomain = (List<Number>) v.getConstraintData().get("domain");
                for (Number n : rawDomain) domain.add(n.intValue());
            } else {
                for (int i = 1; i <= vertices.size(); i++) domain.add(i);
            }
            domains.put(v.getId(), domain);
        }

        Map<Long, Integer> assignment = new LinkedHashMap<>();
        List<Map<String, Object>> steps = new ArrayList<>();
        boolean solved = backtrack(vertices, edges, domains, assignment, steps, 0);

        Map<String, Object> resultData = new LinkedHashMap<>();
        resultData.put("solved", solved);
        resultData.put("assignment", assignment);
        resultData.put("steps", steps);
        resultData.put("variableCount", vertices.size());
        resultData.put("constraintCount", edges.size());

        return AlgorithmResult.builder()
                .algorithmName("CP Solver")
                .success(solved)
                .result(resultData)
                .steps(steps)
                .build();
    }

    private boolean backtrack(List<Vertex> vertices, List<Edge> edges,
                              Map<Long, List<Integer>> domains,
                              Map<Long, Integer> assignment,
                              List<Map<String, Object>> steps, int depth) {
        if (assignment.size() == vertices.size()) {
            steps.add(Map.of("type", "solution", "assignment", new LinkedHashMap<>(assignment)));
            return true;
        }

        Vertex nextVar = null;
        int minDomain = Integer.MAX_VALUE;
        for (Vertex v : vertices) {
            if (!assignment.containsKey(v.getId())) {
                int domSize = domains.get(v.getId()).size();
                if (domSize < minDomain) {
                    minDomain = domSize;
                    nextVar = v;
                }
            }
        }

        for (int value : domains.get(nextVar.getId())) {
            assignment.put(nextVar.getId(), value);
            steps.add(Map.of(
                    "type", "assign",
                    "variable", nextVar.getId(),
                    "value", value,
                    "depth", depth));

            if (isConsistent(nextVar.getId(), value, edges, assignment)) {
                if (backtrack(vertices, edges, domains, assignment, steps, depth + 1)) {
                    return true;
                }
            }

            assignment.remove(nextVar.getId());
            steps.add(Map.of(
                    "type", "backtrack",
                    "variable", nextVar.getId(),
                    "value", value,
                    "depth", depth));
        }
        return false;
    }

    private boolean isConsistent(Long varId, int value, List<Edge> edges, Map<Long, Integer> assignment) {
        for (Edge e : edges) {
            String constraintType = "all-diff";
            if (e.getConstraintData() != null && e.getConstraintData().containsKey("type")) {
                constraintType = (String) e.getConstraintData().get("type");
            }

            Long neighborId = null;
            if (e.getSource().getId().equals(varId)) {
                neighborId = e.getTarget().getId();
            } else if (e.getTarget().getId().equals(varId)) {
                neighborId = e.getSource().getId();
            }

            if (neighborId != null && assignment.containsKey(neighborId)) {
                int neighborValue = assignment.get(neighborId);
                switch (constraintType) {
                    case "all-diff":
                        if (value == neighborValue) return false;
                        break;
                    case "less-than":
                        if (value >= neighborValue) return false;
                        break;
                    case "greater-than":
                        if (value <= neighborValue) return false;
                        break;
                }
            }
        }
        return true;
    }
}