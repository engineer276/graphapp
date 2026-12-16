package com.graphapp.service.execution;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Shared engine that executes user-submitted code inside a per-language sandbox Docker container.
 * Used by both admin test execution and user algorithm execution flows.
 */
@Slf4j
@Service
public class SandboxExecutionEngine {

    @Value("${app.sandbox.timeout-seconds:30}")
    private int timeoutSeconds;

    @Value("${app.sandbox.memory-limit:256m}")
    private String memoryLimit;

    /**
     * Execute source code inside a sandbox Docker container for the given language.
     *
     * @param sourceCode the source code to execute
     * @param language   language name (e.g. "JAVA", "PYTHON", "CPP")
     * @param input      stdin input for the program (may be null or empty)
     * @return SandboxResult containing output, execution time, and status
     */
    public SandboxResult executeInSandbox(String sourceCode, String language, String input) {
        long start = System.currentTimeMillis();
        String cidFile = null;
        try {
            String lang = language.toLowerCase();
            String image = "graph-sandbox-" + lang + ":latest";
            String fileName = fileNameFor(lang);

            String b64Code = Base64.getEncoder().encodeToString(sourceCode.getBytes(StandardCharsets.UTF_8));
            String b64Input = (input != null && !input.isEmpty())
                    ? Base64.getEncoder().encodeToString(input.getBytes(StandardCharsets.UTF_8))
                    : "";

            String shellCmd = buildSandboxCommand(lang, fileName, b64Code, b64Input);

            Path cidPath = Files.createTempFile("sandbox-", ".cid");
            cidFile = cidPath.toString();
            // Docker creates the CID file and refuses an existing path.
            Files.delete(cidPath);

            if (log.isDebugEnabled()) {
                log.debug("Sandbox exec [{}]: image={}, codeSize={}, hasInput={}",
                        language, image, sourceCode.length(), !b64Input.isEmpty());
            }

            String[] dockerArgs = {
                    "docker", "run", "--rm",
                    "--memory", memoryLimit,
                    "--memory-swap", memoryLimit,
                    "--cpus", "1",
                    "--network", "none",
                    "--pids-limit", "128",
                    "--cap-drop", "ALL",
                    "--read-only",
                    "--tmpfs", "/tmp:rw,size=64m,mode=1777",
                    "--security-opt", "no-new-privileges",
                    "--user", "1000:1000",
                    "--cidfile", cidFile,
                    "--entrypoint", "sh",
                    image,
                    "-c", shellCmd
            };

            ProcessBuilder pb = new ProcessBuilder(dockerArgs);
            Process process = pb.start();

            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            long elapsed = System.currentTimeMillis() - start;

            if (!finished) {
                killSandboxContainer(cidFile);
                process.destroyForcibly();
                log.warn("Sandbox execution timed out after {}s for language '{}'", timeoutSeconds, language);
                return SandboxResult.builder()
                        .output("")
                        .executionTimeMs(elapsed)
                        .success(false)
                        .error("Execution timed out after " + timeoutSeconds + " seconds.")
                        .build();
            }

            int exitCode = process.exitValue();
            String stdout = readAll(process.getInputStream());
            String stderr = readAll(process.getErrorStream());

            if (log.isDebugEnabled()) {
                log.debug("Sandbox result [{}]: exitCode={}, stdoutSize={}, stderrLength={}",
                        language, exitCode, stdout.length(), stderr.length());
            }

            if (exitCode != 0) {
                String errorMsg = stderr.isEmpty() ? "Process exited with code " + exitCode : stderr;
                return SandboxResult.builder()
                        .output(stdout)
                        .executionTimeMs(elapsed)
                        .success(false)
                        .error(errorMsg)
                        .build();
            }

            return SandboxResult.builder()
                    .output(stdout)
                    .executionTimeMs(elapsed)
                    .success(true)
                    .error(null)
                    .build();

        } catch (IOException | InterruptedException e) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("Sandbox execution error: {}: {}", e.getClass().getSimpleName(), e.getMessage());
            return SandboxResult.builder()
                    .output("")
                    .executionTimeMs(elapsed)
                    .success(false)
                    .error("Execution error: " + e.getMessage())
                    .build();
        } finally {
            if (cidFile != null) {
                try {
                    Files.deleteIfExists(Path.of(cidFile));
                } catch (IOException ignored) {
                    // best-effort cleanup of cidfile
                }
            }
        }
    }

    private void killSandboxContainer(String cidFile) {
        try {
            String cid = Files.readString(Path.of(cidFile)).trim();
            if (!cid.isEmpty()) {
                new ProcessBuilder("docker", "kill", cid).start().waitFor();
                new ProcessBuilder("docker", "rm", "-f", cid).start().waitFor();
            }
        } catch (IOException | InterruptedException e) {
            log.warn("Failed to stop sandbox container from cidfile {}: {}", cidFile, e.getMessage());
        }
    }

    private static String buildSandboxCommand(String lang, String fileName,
                                               String b64Code, String b64Input) {
        String cmd = "printf '%s' '" + b64Code + "' | base64 -d > /tmp/" + fileName;
        if (!b64Input.isEmpty()) {
            cmd += " && printf '%s' '" + b64Input + "' | base64 -d > /tmp/input.txt";
        }

        String stdinRedirect = b64Input.isEmpty() ? "" : " < /tmp/input.txt";

        String execCmd = switch (lang) {
            case "python" -> "python /tmp/" + fileName;
            case "java" -> "javac -d /tmp /tmp/" + fileName + " && java -cp /tmp Solution";
            case "cpp" -> "g++ -O2 -o /tmp/solution /tmp/" + fileName + " && /tmp/solution";
            default -> throw new IllegalArgumentException("Unsupported language: " + lang);
        };

        cmd += " && " + execCmd + stdinRedirect;
        return cmd;
    }

    private static String fileNameFor(String lang) {
        return switch (lang) {
            case "java" -> "Solution.java";
            case "python" -> "solution.py";
            case "cpp" -> "solution.cpp";
            default -> throw new IllegalArgumentException("Unsupported language: " + lang);
        };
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
}
