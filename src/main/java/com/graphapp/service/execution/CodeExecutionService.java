package com.graphapp.service.execution;

import com.graphapp.dto.CodeExecutionResult;
import com.graphapp.model.Language;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class CodeExecutionService {

    @Value("${app.sandbox.timeout-seconds:30}")
    private int timeoutSeconds;
    private static final String IMAGE_PYTHON = "graph-sandbox-python:latest";
    private static final String IMAGE_JAVA = "graph-sandbox-java:latest";
    private static final String IMAGE_CPP = "graph-sandbox-cpp:latest";

    /**
     * Execute the given source code inside an isolated Docker container.
     * The container has no network, limited memory and CPU, and runs the code
     * with the provided input piped to stdin.
     */
    public CodeExecutionResult execute(Language language, String sourceCode, String input) {
        if (!dockerAvailable()) {
            return CodeExecutionResult.builder()
                    .success(false)
                    .exitCode(-1)
                    .stdout("")
                    .stderr("Docker is not available on this host. Sandbox execution is disabled.")
                    .timedOut(false)
                    .build();
        }

        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("sandbox");
            String[] fileAndCmd = prepareSource(language, workDir, sourceCode);
            String fileName = fileAndCmd[0];
            String[] runCmd = buildRunCommand(language, fileName);

            List<String> dockerArgs = List.of(
                    "docker", "run", "--rm",
                    "--network", "none",
                    "--memory", "256m",
                    "--cpus", "1.0",
                    "--pids-limit", "128",
                    "-v", workDir.toAbsolutePath() + ":/code:ro",
                    imageFor(language),
                    "sh", "-c", String.join(" ", runCmd)
            );

            ProcessBuilder pb = new ProcessBuilder(dockerArgs);
            pb.redirectErrorStream(false);
            Process process = pb.start();

            if (input != null && !input.isEmpty()) {
                try (var os = process.getOutputStream()) {
                    os.write(input.getBytes());
                }
            } else {
                process.getOutputStream().close();
            }

            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return CodeExecutionResult.builder()
                        .success(false)
                        .exitCode(-1)
                        .stdout(readAll(process.getInputStream()))
                        .stderr("Execution timed out after " + timeoutSeconds + " seconds.")
                        .timedOut(true)
                        .build();
            }

            String stdout = readAll(process.getInputStream());
            String stderr = readAll(process.getErrorStream());
            int exitCode = process.exitValue();

            return CodeExecutionResult.builder()
                    .success(exitCode == 0)
                    .exitCode(exitCode)
                    .stdout(stdout)
                    .stderr(stderr)
                    .timedOut(false)
                    .build();

        } catch (IOException | InterruptedException e) {
            return CodeExecutionResult.builder()
                    .success(false)
                    .exitCode(-1)
                    .stdout("")
                    .stderr("Execution error: " + e.getMessage())
                    .timedOut(false)
                    .build();
        } finally {
            cleanup(workDir);
        }
    }

    private String[] prepareSource(Language language, Path workDir, String sourceCode) throws IOException {
        String fileName;
        switch (language) {
            case JAVA -> {
                fileName = "Solution.java";
                Files.writeString(workDir.resolve(fileName), sourceCode);
            }
            case CPP -> {
                fileName = "solution.cpp";
                Files.writeString(workDir.resolve(fileName), sourceCode);
            }
            case PYTHON -> {
                fileName = "solution.py";
                Files.writeString(workDir.resolve(fileName), sourceCode);
            }
            default -> throw new IllegalArgumentException("Unsupported language: " + language);
        }
        return new String[]{fileName};
    }

    private String[] buildRunCommand(Language language, String fileName) {
        return switch (language) {
            case PYTHON -> new String[]{"python", "/code/" + fileName};
            case JAVA -> new String[]{"javac", "/code/" + fileName, "&&", "java", "-cp", "/code", "Solution"};
            case CPP -> new String[]{"g++", "-O2", "-o", "/code/solution", "/code/" + fileName, "&&", "/code/solution"};
        };
    }

    private String imageFor(Language language) {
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

    private String readAll(java.io.InputStream is) throws IOException {
        try (is) {
            return new String(is.readAllBytes()).trim();
        }
    }

    private void cleanup(Path workDir) {
        if (workDir == null) {
            return;
        }
        try (var paths = Files.walk(workDir)) {
            paths.sorted((a, b) -> b.compareTo(a))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }
}
