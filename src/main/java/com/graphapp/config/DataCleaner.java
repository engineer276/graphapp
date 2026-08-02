package com.graphapp.config;

import com.graphapp.model.AlgorithmSource;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.seed-data.clear-on-startup", havingValue = "true")
public class DataCleaner implements CommandLineRunner {

    private final AlgorithmDefinitionRepository algorithmDefinitionRepository;

    @Override
    public void run(String... args) {
        int count = algorithmDefinitionRepository.findBySource(AlgorithmSource.BUILTIN).size();
        if (count > 0) {
            algorithmDefinitionRepository.deleteBySource(AlgorithmSource.BUILTIN);
            log.info("Cleared {} built-in algorithm(s) from database", count);
        } else {
            log.info("No built-in algorithms to clear");
        }
    }
}
