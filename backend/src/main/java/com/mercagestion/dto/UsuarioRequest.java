package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.NombreRol;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Builder
public record UsuarioRequest(
        @NotBlank(message = "El usuario es obligatorio.")
        @Pattern(regexp = "^[a-z0-9._-]{3,40}$",
                message = "El usuario debe tener de 3 a 40 caracteres: minúsculas, números, punto, guion o guion bajo.") String username,
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.") String password,
        @NotBlank(message = "El nombre completo es obligatorio.")
        @Size(max = 120, message = "El nombre completo admite hasta 120 caracteres.") String nombreCompleto,
        @NotNull(message = "Elija el rol del usuario.") NombreRol rol,
        Boolean activo) {
}
