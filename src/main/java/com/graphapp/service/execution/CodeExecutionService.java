package com.graphapp.service.execution;

import com.graphapp.dto.CodeExecutionResult;
import com.graphapp.model.Language;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class CodeExecutionService {

    private final SandboxExecutionEngine sandboxExecutionEngine;

    private static final String IMAGE_PYTHON = "graph-sandbox-python:latest";
    private static final String IMAGE_JAVA = "graph-sandbox-java:latest";
    private static final String IMAGE_CPP = "graph-sandbox-cpp:latest";

    public CodeExecutionService(SandboxExecutionEngine sandboxExecutionEngine) {
        this.sandboxExecutionEngine = sandboxExecutionEngine;
    }

    public CodeExecutionResult execute(Language language, String sourceCode, String input) {
        if (!dockerAvailable()) {
            log.warn("Sandbox execution blocked: Docker is not available on this host");
            return CodeExecutionResult.builder()
                    .success(false)
                    .exitCode(-1)
                    .stdout("")
                    .stderr("Docker is not available on this host. Sandbox execution is disabled.")
                    .timedOut(false)
                    .build();
        }

        String image = imageFor(language);
        if (!imageExists(image)) {
            log.warn("Sandbox execution blocked: image '{}' not built", image);
            return CodeExecutionResult.builder()
                    .success(false)
                    .exitCode(-1)
                    .stdout("")
                    .stderr("Sandbox image '" + image + "' is not built. Run: docker compose --profile sandbox build")
                    .timedOut(false)
                    .build();
        }

        SandboxResult sandboxResult = sandboxExecutionEngine.executeInSandbox(
                sourceCode, language.name(), input);

        return CodeExecutionResult.builder()
                .success(sandboxResult.isSuccess())
                .exitCode(sandboxResult.isSuccess() ? 0 : -1)
                .stdout(sandboxResult.getOutput() != null ? sandboxResult.getOutput() : "")
                .stderr(sandboxResult.getError() != null ? sandboxResult.getError() : "")
                .timedOut(sandboxResult.getError() != null
                        && sandboxResult.getError().contains("timed out"))
                .build();
    }

    private static String imageFor(Language language) {
        return switch (language) {
            case PYTHON -> IMAGE_PYTHON;
            case JAVA -> IMAGE_JAVA;
            case CPP -> IMAGE_CPP;
        };
    }

    private boolean dockerAvailable() {
        try {
            Process process = new ProcessBuilder("docker", "info").start();
            return process.waitFor(5, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    private static boolean imageExists(String image) {
        try {
            Process process = new ProcessBuilder("docker", "image", "inspect", image).start();
            boolean done = process.waitFor(10, TimeUnit.SECONDS);
            if (!done) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }
}
