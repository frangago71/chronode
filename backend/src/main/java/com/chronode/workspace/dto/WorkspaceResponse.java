package com.chronode.workspace.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WorkspaceResponse(
    UUID id,
    String name,
    String code,
    String description,
    Instant createdAt,
    Instant updatedAt,
    List<WorkspaceMemberResponse> members
) {
}
