package com.graphapp.config;

import com.graphapp.model.*;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import com.graphapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed-data.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;
    private final PasswordEncoder passwordEncoder;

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
                .password(passwordEncoder.encode("Admin@123"))
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();
        userRepository.save(admin);
    }

    private void seedBuiltinAlgorithms() {
        List<AlgorithmDefinition> definitions = List.of(
                builtin("dijkstra", "Dijkstra Shortest Path", "Shortest Path", "O((V+E) log V)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED")),
                builtin("bellman-ford", "Bellman-Ford", "Shortest Path", "O(VE)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED")),
                builtin("astar", "A* Search", "Shortest Path", "O(E)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED")),
                builtin("kruskal", "Kruskal MST", "Minimum Spanning Tree", "O(E log E)",
                        "O(V)", List.of("UNDIRECTED")),
                builtin("prim", "Prim MST", "Minimum Spanning Tree", "O((V+E) log V)",
                        "O(V)", List.of("UNDIRECTED")),
                builtin("bfs", "Breadth-First Search", "Traversal", "O(V+E)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED")),
                builtin("dfs", "Depth-First Search", "Traversal", "O(V+E)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED")),
                builtin("pagerank", "PageRank", "Centrality", "O(E k)",
                        "O(V)", List.of("UNDIRECTED", "DIRECTED")),
                builtin("maxclique", "Max Clique", "Clique", "O(2^V) heuristic",
                        "O(2^V)", List.of("UNDIRECTED")),
                builtin("graphcoloring", "Graph Coloring", "Graph Coloring", "O(2^V) heuristic",
                        "O(V)", List.of("UNDIRECTED")),
                builtin("louvain", "Louvain Community Detection", "Community Detection", "O(E)",
                        "O(V)", List.of("UNDIRECTED"))
        );

        for (AlgorithmDefinition def : definitions) {
            if (algorithmDefinitionRepository.findByBuiltinServiceName(def.getBuiltinServiceName()).isEmpty()) {
                algorithmDefinitionRepository.save(def);
            }
        }
    }

    private AlgorithmDefinition builtin(String serviceName, String name, String category,
                                        String time, String space, List<String> graphTypes) {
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
                .build();
    }
}
