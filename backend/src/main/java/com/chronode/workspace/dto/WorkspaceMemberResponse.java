package com.chronode.workspace.dto;

import com.chronode.workspace.WorkspaceRole;
import java.util.UUID;

public record WorkspaceMemberResponse(
    UUID userId,
    String email,
    String fullName,
    WorkspaceRole role
) {
}
