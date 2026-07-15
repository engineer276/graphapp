package com.graphapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImportRequest {

    @NotBlank(message = "Graph name is required")
    private String name;

    @NotNull(message = "Format is required")
    private ImportFormat format;

    @NotBlank(message = "Data is required")
    private String data;
}
