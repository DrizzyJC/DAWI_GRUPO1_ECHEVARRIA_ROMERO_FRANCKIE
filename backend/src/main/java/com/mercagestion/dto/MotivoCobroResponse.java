package com.mercagestion.dto;

import lombok.Builder;
@Builder
public record MotivoCobroResponse(Long id, String nombre, String descripcion, boolean activo) {
}
