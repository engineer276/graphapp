package com.graphapp.controller;

import com.graphapp.model.RoleUpgradeRequest;
import com.graphapp.repository.RoleUpgradeRequestRepository;
import com.graphapp.service.AuthService;
import com.graphapp.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;
    @Mock
    private AuthService authService;
    @Mock
    private RoleUpgradeRequestRepository roleUpgradeRequestRepository;

    @TempDir
    Path tempDir;

    private UserController controller;

    @BeforeEach
    void setUp() throws Exception {
        controller = new UserController(userService, authService, roleUpgradeRequestRepository);
        Field f = UserController.class.getDeclaredField("cvUploadDir");
        f.setAccessible(true);
        f.set(controller, tempDir.toString());
    }

    @Test
    void serveCv_returnsPdfInline() throws Exception {
        String filename = "550e8400-e29b-41d4-a716-446655440000.pdf";
        byte[] pdfBytes = "%PDF-1.4 test cv".getBytes();
        Files.write(tempDir.resolve(filename), pdfBytes);

        RoleUpgradeRequest req = RoleUpgradeRequest.builder().id(1L).cvFilePath(filename).build();
        when(roleUpgradeRequestRepository.findById(1L)).thenReturn(Optional.of(req));

        ResponseEntity<Resource> response = controller.serveCv(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("inline"));
        assertNotNull(response.getBody());
        assertArrayEquals(pdfBytes, response.getBody().getInputStream().readAllBytes());
    }

    @Test
    void serveCv_404MissingRequest() {
        when(roleUpgradeRequestRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.serveCv(999L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void serveCv_404MissingFile() {
        RoleUpgradeRequest req = RoleUpgradeRequest.builder()
                .id(2L)
                .cvFilePath("missing-uuid.pdf")
                .build();
        when(roleUpgradeRequestRepository.findById(2L)).thenReturn(Optional.of(req));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.serveCv(2L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void serveCv_blocksPathTraversal() {
        RoleUpgradeRequest req = RoleUpgradeRequest.builder()
                .id(3L)
                .cvFilePath("../../etc/passwd")
                .build();
        when(roleUpgradeRequestRepository.findById(3L)).thenReturn(Optional.of(req));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.serveCv(3L));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void serveCv_blocksBackslashPath() {
        RoleUpgradeRequest req = RoleUpgradeRequest.builder()
                .id(4L)
                .cvFilePath("..\\windows\\system32")
                .build();
        when(roleUpgradeRequestRepository.findById(4L)).thenReturn(Optional.of(req));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.serveCv(4L));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void serveCv_blocksAbsolutePath() {
        RoleUpgradeRequest req = RoleUpgradeRequest.builder()
                .id(5L)
                .cvFilePath("/etc/passwd")
                .build();
        when(roleUpgradeRequestRepository.findById(5L)).thenReturn(Optional.of(req));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.serveCv(5L));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}