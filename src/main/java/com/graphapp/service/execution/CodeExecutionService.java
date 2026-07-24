package com.graphapp.service.execution;

import com.graphapp.dto.CodeExecutionResult;
import com.graphapp.model.Language;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class CodeExecutionService {

    @Value("${app.sandbox.timeout-seconds:30}")
    private int timeoutSeconds;

    @Value("${app.sandbox.memory-limit:256m}")
    private String memoryLimit;

    private static final String IMAGE_PYTHON = "graph-sandbox-python:latest";
    private static final String IMAGE_JAVA = "graph-sandbox-java:latest";
    private static final String IMAGE_CPP = "graph-sandbox-cpp:latest";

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

        try {
            String b64Code = Base64.getEncoder().encodeToString(sourceCode.getBytes(StandardCharsets.UTF_8));
            String b64Input = (input != null && !input.isEmpty())
                    ? Base64.getEncoder().encodeToString(input.getBytes(StandardCharsets.UTF_8))
                    : "";

            String shellCmd = buildSandboxCommand(language, b64Code, b64Input);

            if (log.isDebugEnabled()) {
                log.debug("Sandbox exec [{}]: image={}, codeSize={}, hasInput={}, cmdLen={}",
                        language, image, sourceCode.length(), !b64Input.isEmpty(), shellCmd.length());
            }

            String[] dockerArgs = {
                    "docker", "run", "--rm",
                    "--network", "none",
                    "--memory", memoryLimit,
                    "--cpus", "1.0",
                    "--pids-limit", "128",
                    "--entrypoint", "sh",
                    image,
                    "-c", shellCmd
            };

            ProcessBuilder pb = new ProcessBuilder(dockerArgs);
            // Don't redirect error stream — Docker already separates container stdout/stderr
            Process process = pb.start();

            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                log.warn("Sandbox execution timed out after {}s for image '{}'", timeoutSeconds, image);
                return CodeExecutionResult.builder()
                        .success(false)
                        .exitCode(-1)
                        .stdout("")
                        .stderr("Execution timed out after " + timeoutSeconds + " seconds.")
                        .timedOut(true)
                        .build();
            }

            int exitCode = process.exitValue();
            String stdout = readAll(process.getInputStream());
            String stderr = readAll(process.getErrorStream());

            if (log.isDebugEnabled()) {
                log.debug("Sandbox result [{}]: exitCode={}, stdoutSize={}, stderrSize={}",
                        language, exitCode, stdout.length(), stderr.length());
            }

            return CodeExecutionResult.builder()
                    .success(exitCode == 0)
                    .exitCode(exitCode)
                    .stdout(stdout)
                    .stderr(stderr)
                    .timedOut(false)
                    .build();

        } catch (IOException | InterruptedException e) {
            log.error("Sandbox execution error [{}]: {}: {}", language, e.getClass().getSimpleName(), e.getMessage());
            return CodeExecutionResult.builder()
                    .success(false)
                    .exitCode(-1)
                    .stdout("")
                    .stderr("Execution error: " + e.getMessage())
                    .timedOut(false)
                    .build();
        }
    }

    private static String buildSandboxCommand(Language language, String b64Code, String b64Input) {
        String fileName = fileNameFor(language);
        String cmd = "printf '%s' '" + b64Code + "' | base64 -d > /tmp/" + fileName;
        if (!b64Input.isEmpty()) {
            cmd += " && printf '%s' '" + b64Input + "' | base64 -d > /tmp/input.txt";
        }
        String stdinRedirect = b64Input.isEmpty() ? "" : " < /tmp/input.txt";
        cmd += " && " + switch (language) {
            case PYTHON -> "python /tmp/" + fileName;
            case JAVA -> "javac -d /tmp /tmp/" + fileName + " && java -cp /tmp Solution";
            case CPP -> "g++ -O2 -o /tmp/solution /tmp/" + fileName + " && /tmp/solution";
        } + stdinRedirect;

        return cmd;
    }

    private static String fileNameFor(Language language) {
        return switch (language) {
            case JAVA -> "Solution.java";
            case CPP -> "solution.cpp";
            case PYTHON -> "solution.py";
        };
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

    static String readAll(java.io.InputStream is) throws IOException {
        if (is == null) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            String separator = "";
            while ((line = reader.readLine()) != null) {
                sb.append(separator).append(line);
                separator = "\n";
            }
            return sb.toString();
        }
    }

    static String truncate(String s, int max) {
        if (s == null) return "null";
        return s.length() <= max ? s : s.substring(0, max) + "... (" + s.length() + " chars total)";
    }
}
