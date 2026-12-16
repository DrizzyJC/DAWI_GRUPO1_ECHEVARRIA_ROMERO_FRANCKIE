package com.mercagestion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MotivoCobroRequest(
        @NotBlank(message = "El nombre del motivo es obligatorio.")
        @Size(max = 80, message = "El nombre del motivo admite hasta 80 caracteres.") String nombre,
        @Size(max = 200, message = "La descripción admite hasta 200 caracteres.") String descripcion,
        Boolean activo) {
}
