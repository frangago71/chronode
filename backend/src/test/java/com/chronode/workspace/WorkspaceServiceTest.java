package com.chronode.workspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.chronode.exception.UnauthorizedAccessException;
import com.chronode.security.UserPrincipal;
import com.chronode.user.User;
import com.chronode.user.UserRepository;
import com.chronode.workspace.dto.CreateWorkspaceRequest;
import com.chronode.workspace.dto.UpdateWorkspaceRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceTest {

    @Mock
    private WorkspaceRepository workspaceRepository;
    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private WorkspaceService workspaceService;

    @Test
    void deberiaCrearWorkspaceYAsignarOwnerAlUsuarioAutenticado() {
        final User user = user();
        final UserPrincipal principal = UserPrincipal.fromUser(user);
        final Workspace workspace = Workspace.builder().name("Trabajo").code("TRABAJO").description("Equipo").build();
        given(workspaceRepository.existsByCode("TRABAJO")).willReturn(false);
        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(workspaceRepository.save(any(Workspace.class))).willReturn(workspace);
        given(workspaceMemberRepository.save(any(WorkspaceMember.class))).willAnswer(invocation -> invocation.getArgument(0));

        final var response = workspaceService.create(new CreateWorkspaceRequest("Trabajo", "TRABAJO", "Equipo"), principal);

        assertThat(response.name()).isEqualTo("Trabajo");
        assertThat(response.members()).singleElement().satisfies(member -> {
            assertThat(member.role()).isEqualTo(WorkspaceRole.OWNER);
            assertThat(member.userId()).isEqualTo(user.getId());
        });
    }

    @Test
    void deberiaListarSoloWorkspacesVinculadosAlUsuario() {
        final User user = user();
        final Workspace workspace = Workspace.builder().name("Personal").code("PERSONAL").build();
        final WorkspaceMember membership = WorkspaceMember.builder().user(user).workspace(workspace).role(WorkspaceRole.OWNER).build();
        workspace.getMembers().add(membership);
        given(workspaceMemberRepository.findByUserId(user.getId())).willReturn(List.of(membership));

        final var response = workspaceService.findAllForUser(UserPrincipal.fromUser(user));

        assertThat(response).extracting("code").containsExactly("PERSONAL");
    }

    @Test
    void deberiaDenegarConsultaCuandoUsuarioNoEsMiembro() {
        final UUID workspaceId = UUID.randomUUID();
        final User user = user();
        given(workspaceMemberRepository.findByUserIdAndWorkspaceId(user.getId(), workspaceId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceService.findById(workspaceId, UserPrincipal.fromUser(user)))
            .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void deberiaDenegarActualizacionCuandoUsuarioNoEsMiembro() {
        final UUID workspaceId = UUID.randomUUID();
        final User user = user();
        given(workspaceMemberRepository.findByUserIdAndWorkspaceId(user.getId(), workspaceId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceService.update(workspaceId,
            new UpdateWorkspaceRequest("Otro nombre", null), UserPrincipal.fromUser(user)))
            .isInstanceOf(UnauthorizedAccessException.class);
        verify(workspaceRepository, org.mockito.Mockito.never()).save(any(Workspace.class));
    }

    @Test
    void deberiaDenegarActualizacionAUnMiembroSinRolAdministrativo() {
        final User user = user();
        final UUID workspaceId = UUID.randomUUID();
        final Workspace workspace = Workspace.builder().name("Trabajo").code("TRABAJO").build();
        final WorkspaceMember membership = WorkspaceMember.builder().user(user).workspace(workspace).role(WorkspaceRole.MEMBER).build();
        given(workspaceMemberRepository.findByUserIdAndWorkspaceId(user.getId(), workspaceId)).willReturn(Optional.of(membership));

        assertThatThrownBy(() -> workspaceService.update(workspaceId,
            new UpdateWorkspaceRequest("Otro nombre", null), UserPrincipal.fromUser(user)))
            .isInstanceOf(UnauthorizedAccessException.class)
            .hasMessageContaining("OWNER o ADMIN");
        verify(workspaceRepository, org.mockito.Mockito.never()).save(any(Workspace.class));
    }

    private User user() {
        final User user = User.builder().email("user@chronode.com").fullName("Usuario")
            .passwordHash("hash").enabled(true).build();
        user.setId(UUID.randomUUID());
        return user;
    }
}
