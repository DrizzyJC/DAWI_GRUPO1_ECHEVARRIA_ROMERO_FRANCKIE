package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.EstadoItem;
import java.math.BigDecimal;
import java.time.LocalDate;

@Builder
public record ItemDeudaResponse(
        Long id,
        Long deudaId,
        Long puestoId,
        String puestoCodigo,
        Long motivoCobroId,
        String motivo,
        String descripcion,
        BigDecimal importe,
        EstadoItem estado,
        LocalDate fechaEmision,
        Long pagoId) {
}
