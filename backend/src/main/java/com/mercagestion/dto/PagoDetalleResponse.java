package com.mercagestion.dto;

import lombok.Builder;
import java.math.BigDecimal;

@Builder
public record PagoDetalleResponse(Long itemId, String puestoCodigo, String motivo, String descripcion, BigDecimal importePagado) {
}
