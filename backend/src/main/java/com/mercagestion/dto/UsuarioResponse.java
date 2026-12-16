package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.NombreRol;

@Builder
public record UsuarioResponse(Long id, String username, String nombreCompleto, boolean activo, NombreRol rol) {
}
