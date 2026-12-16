package com.mercagestion.dto;

import lombok.Builder;
import java.math.BigDecimal;

@Builder
public record LoteResponse(Long loteId, int totalItems, BigDecimal totalImporte, String nombreArchivo) {
}
