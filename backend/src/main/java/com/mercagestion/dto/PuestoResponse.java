package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.TipoPropietario;
import java.math.BigDecimal;

@Builder
public record PuestoResponse(
        Long id,
        String codigo,
        String sector,
        String rubro,
        BigDecimal areaM2,
        Estado estado,
        TipoPropietario tipoPropietario,
        Long socioId,
        String socioNombre,
        String socioDni) {
}
