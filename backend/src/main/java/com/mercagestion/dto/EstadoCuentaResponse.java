package com.mercagestion.dto;

import lombok.Builder;
import java.math.BigDecimal;
import java.util.List;

@Builder
public record EstadoCuentaResponse(
        TitularResponse titular,
        List<ItemDeudaResponse> items,
        BigDecimal totalPendiente,
        BigDecimal totalPagado) {
}
