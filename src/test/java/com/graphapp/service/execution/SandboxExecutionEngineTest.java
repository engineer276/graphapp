package com.graphapp.service.execution;

import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SandboxExecutionEngineTest {
    @Test
    void letsDockerCreateTheCidFileAndCleansItAfterExecution() throws Exception {
        SandboxExecutionEngine engine = new SandboxExecutionEngine();
        ReflectionTestUtils.setField(engine, "timeoutSeconds", 1);
        ReflectionTestUtils.setField(engine, "memoryLimit", "256m");
        Process process = mock(Process.class);
        when(process.waitFor(1, TimeUnit.SECONDS)).thenReturn(true);
        when(process.exitValue()).thenReturn(0);
        when(process.getInputStream()).thenReturn(new ByteArrayInputStream("ok".getBytes()));
        when(process.getErrorStream()).thenReturn(new ByteArrayInputStream(new byte[0]));
        AtomicReference<Path> cidPath = new AtomicReference<>();

        try (MockedConstruction<ProcessBuilder> ignored = mockConstruction(ProcessBuilder.class,
                (builder, context) -> {
                    String[] command = (String[]) context.arguments().get(0);
                    Path cid = Path.of(command[Arrays.asList(command).indexOf("--cidfile") + 1]);
                    cidPath.set(cid);
                    when(builder.start()).thenAnswer(invocation -> {
                        if (Files.exists(cid)) {
                            throw new IOException("Docker refuses an existing --cidfile");
                        }
                        Files.writeString(cid, "test-container-id");
                        return process;
                    });
                })) {
            SandboxResult result = engine.executeInSandbox("print('ok')", "PYTHON", "");
            assertTrue(result.isSuccess(), result.getError());
            assertEquals("ok", result.getOutput());
        }
        assertNotNull(cidPath.get());
        assertFalse(Files.exists(cidPath.get()), "CID file must be removed after execution");
    }
}
