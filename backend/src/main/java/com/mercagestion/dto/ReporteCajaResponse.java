package com.mercagestion.dto;

import lombok.Builder;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Builder
public record ReporteCajaResponse(
        LocalDate fecha,
        List<CajaPagoResponse> pagos,
        List<TotalPorMedioResponse> porMedioPago,
        List<TotalPorUsuarioResponse> porUsuario,
        int cantidadPagos,
        BigDecimal totalGeneral) {
}
