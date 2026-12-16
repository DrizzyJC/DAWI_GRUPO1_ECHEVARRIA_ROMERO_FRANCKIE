package com.mercagestion.dto;

import lombok.Builder;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Builder
public record ReporteDeudasResponse(
        LocalDateTime generadoEn,
        List<DeudaSocioResponse> socios,
        int cantidadItems,
        BigDecimal totalGeneral) {
}
