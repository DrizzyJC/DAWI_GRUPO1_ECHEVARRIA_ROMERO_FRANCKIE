package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.MedioPago;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Builder
public record PagoResponse(
        Long id,
        LocalDateTime fechaHora,
        BigDecimal total,
        MedioPago medioPago,
        String nroOperacion,
        TitularResponse titular,
        String usuario,
        List<PagoDetalleResponse> detalle) {
}
