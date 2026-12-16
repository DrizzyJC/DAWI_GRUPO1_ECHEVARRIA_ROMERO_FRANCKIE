package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.TipoPropietario;

@Builder
public record TitularResponse(TipoPropietario tipo, Long socioId, String nombre, String dni) {
}
