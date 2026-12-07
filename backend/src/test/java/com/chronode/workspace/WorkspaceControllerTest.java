package com.chronode.workspace;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.chronode.config.SecurityConfig;
import com.chronode.security.CustomUserDetailsService;
import com.chronode.security.UserPrincipal;
import com.chronode.security.jwt.JwtAuthenticationEntryPoint;
import com.chronode.security.jwt.JwtAuthenticationFilter;
import com.chronode.security.jwt.JwtTokenProvider;
import com.chronode.workspace.dto.CreateWorkspaceRequest;
import com.chronode.workspace.dto.WorkspaceMemberResponse;
import com.chronode.workspace.dto.WorkspaceResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.chronode.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(WorkspaceController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class})
class WorkspaceControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private WorkspaceService workspaceService;
    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void deberiaRechazarListadoSinAutenticacion() throws Exception {
        mockMvc.perform(get("/api/v1/workspaces"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deberiaListarWorkspacesDelPrincipalAutenticado() throws Exception {
        final UserPrincipal principal = principal();
        final WorkspaceResponse response = response(principal.getId());
        given(workspaceService.findAllForUser(principal)).willReturn(List.of(response));

        mockMvc.perform(get("/api/v1/workspaces").with(user(principal)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].code").value("TRABAJO"))
            .andExpect(jsonPath("$[0].members[0].role").value("OWNER"));
        verify(workspaceService).findAllForUser(principal);
    }

    @Test
    void deberiaCrearWorkspaceConElPrincipalAutenticado() throws Exception {
        final UserPrincipal principal = principal();
        given(workspaceService.create(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(principal)))
            .willReturn(response(principal.getId()));
        final CreateWorkspaceRequest request = new CreateWorkspaceRequest("Trabajo", "TRABAJO", "Equipo");

        mockMvc.perform(post("/api/v1/workspaces").with(user(principal))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Trabajo"));
    }

    @Test
    void deberiaRechazarCreacionConNombreVacio() throws Exception {
        mockMvc.perform(post("/api/v1/workspaces").with(user(principal()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \",\"code\":\"TRABAJO\",\"description\":null}"))
            .andExpect(status().isBadRequest());
    }

    private UserPrincipal principal() {
        final User user = User.builder().email("user@chronode.com").passwordHash("hash")
            .fullName("Usuario").enabled(true).build();
        user.setId(UUID.randomUUID());
        return UserPrincipal.fromUser(user);
    }

    private WorkspaceResponse response(final UUID userId) {
        return new WorkspaceResponse(UUID.randomUUID(), "Trabajo", "TRABAJO", "Equipo", Instant.now(), Instant.now(),
            List.of(new WorkspaceMemberResponse(userId, "user@chronode.com", "Usuario", WorkspaceRole.OWNER)));
    }
}
