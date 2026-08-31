package com.graphapp.config;

import com.graphapp.model.*;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed-data.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_DEFAULT_PASSWORD:}")
    private String adminDefaultPassword;

    @Override
    public void run(String... args) {
        seedAdmin();
        seedBuiltinAlgorithms();
    }

    private void seedAdmin() {
        if (userRepository.findByEmail("admin@graphapp.com").isPresent()) {
            return;
        }
        User admin = User.builder()
                .email("admin@graphapp.com")
                .username("admin")
                .displayName("Administrator")
                .password(passwordEncoder.encode(resolveAdminPassword()))
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();
        userRepository.save(admin);
    }

    private String resolveAdminPassword() {
        if (adminDefaultPassword == null || adminDefaultPassword.isBlank()) {
            String generated = generateSecurePassword();
            log.warn("ADMIN_DEFAULT_PASSWORD is not set; generated admin password (save this): {}", generated);
            return generated;
        }
        return adminDefaultPassword;
    }

    private String generateSecurePassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void seedBuiltinAlgorithms() {
        List<AlgorithmDefinition> definitions = List.of(
                builtin("dijkstra", "Dijkstra Shortest Path", "Shortest Path", "O((V+E) log V)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED"), VisualizationType.FINAL_PATH),
                builtin("bellman-ford", "Bellman-Ford", "Shortest Path", "O(VE)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED"), VisualizationType.FINAL_PATH),
                builtin("astar", "A* Search", "Shortest Path", "O(E)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED"), VisualizationType.FINAL_PATH),
                builtin("kruskal", "Kruskal MST", "Minimum Spanning Tree", "O(E log E)",
                        "O(V)", List.of("UNDIRECTED"), VisualizationType.FINAL_SUBGRAPH),
                builtin("prim", "Prim MST", "Minimum Spanning Tree", "O((V+E) log V)",
                        "O(V)", List.of("UNDIRECTED"), VisualizationType.FINAL_SUBGRAPH),
                builtin("bfs", "Breadth-First Search", "Traversal", "O(V+E)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED"), VisualizationType.TRAVERSAL_TRAIL),
                builtin("dfs", "Depth-First Search", "Traversal", "O(V+E)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED"), VisualizationType.TRAVERSAL_TRAIL),
                builtin("pagerank", "PageRank", "Centrality", "O(E k)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED"), VisualizationType.VALUE_HEATMAP),
                builtin("maxclique", "Max Clique", "Clique", "O(2^V) heuristic",
                        "O(2^V)", List.of("UNDIRECTED"), VisualizationType.FINAL_SUBGRAPH),
                builtin("graphcoloring", "Graph Coloring", "Graph Coloring", "O(2^V) heuristic",
                        "O(V)", List.of("UNDIRECTED"), VisualizationType.COLORING_ASSIGNMENT),
                builtin("louvain", "Label Propagation Community Detection", "Community Detection", "O(E)",
                        "O(V)", List.of("UNDIRECTED"), VisualizationType.COMMUNITY_CLUSTER)
        );

        for (AlgorithmDefinition def : definitions) {
            var existing = algorithmDefinitionRepository.findByBuiltinServiceName(def.getBuiltinServiceName());
            if (existing.isEmpty()) {
                algorithmDefinitionRepository.save(def);
            } else if (existing.get().getVisualizationType() == null) {
                // Migration: backfill visualizationType on legacy rows
                AlgorithmDefinition row = existing.get();
                row.setVisualizationType(def.getVisualizationType());
                algorithmDefinitionRepository.save(row);
            }
        }
    }

    private AlgorithmDefinition builtin(String serviceName, String name, String category,
                                        String time, String space, List<String> graphTypes,
                                        VisualizationType visualizationType) {
        return AlgorithmDefinition.builder()
                .builtinServiceName(serviceName)
                .name(name)
                .description(name + " algorithm (built-in).")
                .category(category)
                .timeComplexity(time)
                .spaceComplexity(space)
                .source(AlgorithmSource.BUILTIN)
                .status(ApprovalStatus.APPROVED)
                .supportedGraphTypes(graphTypes)
                .visualizationType(visualizationType)
                .build();
    }
}
