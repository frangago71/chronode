package com.chronode.workspace;

import com.chronode.security.UserPrincipal;
import com.chronode.workspace.dto.CreateWorkspaceRequest;
import com.chronode.workspace.dto.UpdateWorkspaceRequest;
import com.chronode.workspace.dto.WorkspaceResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces")
@RequiredArgsConstructor
@Tag(name = "Workspaces", description = "Gestión de espacios de trabajo del usuario autenticado")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    @GetMapping
    @Operation(summary = "Listar workspaces del usuario autenticado")
    public ResponseEntity<List<WorkspaceResponse>> findAll(@AuthenticationPrincipal final UserPrincipal principal) {
        return ResponseEntity.ok(workspaceService.findAllForUser(principal));
    }

    @PostMapping
    @Operation(summary = "Crear un workspace y asignar OWNER al usuario autenticado")
    public ResponseEntity<WorkspaceResponse> create(@Valid @RequestBody final CreateWorkspaceRequest request,
                                                    @AuthenticationPrincipal final UserPrincipal principal) {
        final WorkspaceResponse response = workspaceService.create(request, principal);
        return ResponseEntity.created(URI.create("/api/v1/workspaces/" + response.id())).body(response);
    }

    @GetMapping("/{workspaceId}")
    @Operation(summary = "Consultar un workspace al que pertenece el usuario")
    public ResponseEntity<WorkspaceResponse> findById(@PathVariable final UUID workspaceId,
                                                       @AuthenticationPrincipal final UserPrincipal principal) {
        return ResponseEntity.ok(workspaceService.findById(workspaceId, principal));
    }

    @PutMapping("/{workspaceId}")
    @Operation(summary = "Actualizar un workspace como OWNER o ADMIN")
    public ResponseEntity<WorkspaceResponse> update(@PathVariable final UUID workspaceId,
                                                     @Valid @RequestBody final UpdateWorkspaceRequest request,
                                                     @AuthenticationPrincipal final UserPrincipal principal) {
        return ResponseEntity.ok(workspaceService.update(workspaceId, request, principal));
    }
}
