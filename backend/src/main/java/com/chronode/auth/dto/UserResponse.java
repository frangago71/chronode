package com.chronode.auth.dto;

import com.chronode.user.User;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Datos públicos de un usuario")
public record UserResponse(
    @Schema(description = "Identificador único del usuario", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    UUID id,

    @Schema(description = "Correo electrónico del usuario", example = "usuario@chronode.com")
    String email,

    @Schema(description = "Nombre completo del usuario", example = "Carlos Gómez")
    String fullName
) {

    public static UserResponse fromUser(final User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName());
    }
}
