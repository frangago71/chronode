package com.chronode.workspace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateWorkspaceRequest(
    @NotBlank @Size(max = 100) String name,
    @Size(max = 255) String description
) {
}
