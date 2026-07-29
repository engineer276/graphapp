package com.graphapp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleUpgradeRequestDTO {
    private Long id;
    private Long userId;
    private String username;
    private String requestedRole;
    private String status;
    private String reason;
    private String cvFilePath;
    private String reviewNote;
    private Long reviewedBy;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;
}
