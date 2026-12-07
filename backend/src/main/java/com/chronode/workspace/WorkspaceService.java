package com.chronode.workspace;

import com.chronode.exception.ResourceNotFoundException;
import com.chronode.exception.UnauthorizedAccessException;
import com.chronode.security.UserPrincipal;
import com.chronode.user.User;
import com.chronode.user.UserRepository;
import com.chronode.workspace.dto.CreateWorkspaceRequest;
import com.chronode.workspace.dto.UpdateWorkspaceRequest;
import com.chronode.workspace.dto.WorkspaceMemberResponse;
import com.chronode.workspace.dto.WorkspaceResponse;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;

    public List<WorkspaceResponse> findAllForUser(final UserPrincipal principal) {
        return workspaceMemberRepository.findByUserId(principal.getId()).stream()
            .map(WorkspaceMember::getWorkspace)
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public WorkspaceResponse create(final CreateWorkspaceRequest request, final UserPrincipal principal) {
        if (workspaceRepository.existsByCode(request.code())) {
            throw new IllegalArgumentException("El código de workspace ya está en uso.");
        }
        final User user = userRepository.findById(principal.getId())
            .orElseThrow(() -> new ResourceNotFoundException("No se encontró el usuario autenticado."));
        final Workspace workspace = workspaceRepository.save(Workspace.builder()
            .name(request.name())
            .code(request.code())
            .description(request.description())
            .build());
        final WorkspaceMember membership = workspaceMemberRepository.save(WorkspaceMember.builder()
            .user(user)
            .workspace(workspace)
            .role(WorkspaceRole.OWNER)
            .build());
        workspace.getMembers().add(membership);
        return toResponse(workspace);
    }

    public WorkspaceResponse findById(final UUID workspaceId, final UserPrincipal principal) {
        return toResponse(requireMembership(workspaceId, principal.getId()).getWorkspace());
    }

    @Transactional
    public WorkspaceResponse update(final UUID workspaceId, final UpdateWorkspaceRequest request,
                                    final UserPrincipal principal) {
        final WorkspaceMember membership = requireMembership(workspaceId, principal.getId());
        if (membership.getRole() != WorkspaceRole.OWNER && membership.getRole() != WorkspaceRole.ADMIN) {
            throw new UnauthorizedAccessException("Se requiere el rol OWNER o ADMIN para modificar el workspace.");
        }
        final Workspace workspace = membership.getWorkspace();
        workspace.setName(request.name());
        workspace.setDescription(request.description());
        return toResponse(workspaceRepository.save(workspace));
    }

    private WorkspaceMember requireMembership(final UUID workspaceId, final UUID userId) {
        return workspaceMemberRepository.findByUserIdAndWorkspaceId(userId, workspaceId)
            .orElseThrow(() -> new UnauthorizedAccessException("No tienes acceso a este workspace."));
    }

    private WorkspaceResponse toResponse(final Workspace workspace) {
        final List<WorkspaceMemberResponse> members = workspace.getMembers().stream()
            .map(member -> new WorkspaceMemberResponse(
                member.getUser().getId(), member.getUser().getEmail(), member.getUser().getFullName(), member.getRole()))
            .toList();
        return new WorkspaceResponse(workspace.getId(), workspace.getName(), workspace.getCode(),
            workspace.getDescription(), workspace.getCreatedAt(), workspace.getUpdatedAt(), members);
    }
}
