package com.mercagestion.dto;

import lombok.Builder;
import java.math.BigDecimal;
import java.time.LocalDate;

@Builder
public record DeudaItemReporteResponse(Long itemId, String motivo, String descripcion, LocalDate fechaEmision, BigDecimal importe) {
}
