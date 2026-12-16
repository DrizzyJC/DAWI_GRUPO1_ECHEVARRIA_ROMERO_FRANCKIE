package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.NombreRol;

@Builder
public record LoginResponse(String token, String username, String nombreCompleto, NombreRol rol) {
}
