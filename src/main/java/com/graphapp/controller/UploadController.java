package com.graphapp.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/user")
@PreAuthorize("hasRole('USER')")
public class UploadController {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB
    private static final String ALLOWED_MIME_TYPE = "application/pdf";

    @Value("${app.upload.cv-dir:uploads/cv}")
    private String cvUploadDir;

    @PostMapping("/upload-cv")
    public ResponseEntity<Map<String, String>> uploadCv(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            return ResponseEntity.badRequest().body(Map.of("error", "File size exceeds 5MB limit"));
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.equalsIgnoreCase(ALLOWED_MIME_TYPE)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Only PDF files are allowed"));
        }

        try {
            byte[] content = file.getBytes();
            if (!isPdf(content)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Only PDF files are allowed"));
            }

            Path uploadPath = Paths.get(cvUploadDir).toAbsolutePath();
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Ignore client-supplied extension; force a safe, allowlisted extension.
            String uuidFilename = UUID.randomUUID().toString() + ".pdf";

            Path targetPath = uploadPath.resolve(uuidFilename);
            file.transferTo(targetPath.toFile());

            return ResponseEntity.ok(Map.of("filename", uuidFilename));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to upload file: " + e.getMessage()));
        }
    }
    private static boolean isPdf(byte[] content) {
        if (content == null || content.length < 5) {
            return false;
        }
        return content[0] == '%' && content[1] == 'P' && content[2] == 'D'
                && content[3] == 'F' && content[4] == '-';
    }
}
