package com.graphapp.service.execution;

import com.graphapp.dto.CodeExecutionResult;
import com.graphapp.model.Language;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodeExecutionServiceTest {

    private String readAll(InputStream is) throws Exception {
        Method m = SandboxExecutionEngine.class.getDeclaredMethod("readAll", InputStream.class);
        m.setAccessible(true);
        return (String) m.invoke(null, is);
    }

    @Test
    void readAllReadsSingleLine() throws Exception {
        String result = readAll(new ByteArrayInputStream("ok".getBytes()));
        assertEquals("ok", result);
    }

    @Test
    void readAllReadsMultiLine() throws Exception {
        String result = readAll(new ByteArrayInputStream("line1\nline2\nline3".getBytes()));
        assertEquals("line1\nline2\nline3", result);
    }

    @Test
    void readAllReadsEmptyStream() throws Exception {
        String result = readAll(new ByteArrayInputStream(new byte[0]));
        assertEquals("", result);
    }

    @Test
    void readAllTrimsTrailingNewline() throws Exception {
        String result = readAll(new ByteArrayInputStream("hello\n".getBytes()));
        assertEquals("hello", result);
    }

    @Test
    void readAllHandlesWindowsLineEndings() throws Exception {
        String result = readAll(new ByteArrayInputStream("a\r\nb\r\nc".getBytes()));
        assertEquals("a\nb\nc", result);
    }

    @Test
    void readAllHandlesMultipleTrailingNewlines() throws Exception {
        String result = readAll(new ByteArrayInputStream("ok\n\n\n".getBytes()));
        assertEquals("ok\n\n", result);
    }

    private static CodeExecutionService createService() throws Exception {
        SandboxExecutionEngine engine = new SandboxExecutionEngine();
        Field timeoutField = SandboxExecutionEngine.class.getDeclaredField("timeoutSeconds");
        timeoutField.setAccessible(true);
        timeoutField.set(engine, 30);
        Field memoryField = SandboxExecutionEngine.class.getDeclaredField("memoryLimit");
        memoryField.setAccessible(true);
        memoryField.set(engine, "256m");
        return new CodeExecutionService(engine);
    }
    private static boolean pythonSandboxAvailable() {
        try {
            Process p = new ProcessBuilder("docker", "image", "inspect", "graph-sandbox-python:latest").start();
            return p.waitFor(10, java.util.concurrent.TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    void executePythonPrintOk() throws Exception {
        Assumptions.assumeTrue(pythonSandboxAvailable(),
                "skipping: graph-sandbox-python image not built (run: docker compose --profile sandbox build)");
        CodeExecutionService service = createService();
        CodeExecutionResult result = service.execute(Language.PYTHON, "print('ok')", "{}");

        assertTrue(result.isSuccess(), "sandbox execution should succeed, stderr: " + result.getStderr());
        assertEquals("ok", result.getStdout().trim());
    }

    @Test
    void executePythonReadsInput() throws Exception {
        Assumptions.assumeTrue(pythonSandboxAvailable(),
                "skipping: graph-sandbox-python image not built (run: docker compose --profile sandbox build)");
        CodeExecutionService service = createService();
        String code = "import sys\nprint(sys.stdin.read().strip())";
        CodeExecutionResult result = service.execute(Language.PYTHON, code, "hello sandbox");

        assertTrue(result.isSuccess(), "sandbox execution should succeed, stderr: " + result.getStderr());
        assertEquals("hello sandbox", result.getStdout().trim());
    }
}
