package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.MedioPago;
import java.math.BigDecimal;

@Builder
public record CajaPagoResponse(
        Long id,
        String hora,
        String titular,
        MedioPago medioPago,
        BigDecimal total,
        int cantidadItems,
        String usuario) {
}
