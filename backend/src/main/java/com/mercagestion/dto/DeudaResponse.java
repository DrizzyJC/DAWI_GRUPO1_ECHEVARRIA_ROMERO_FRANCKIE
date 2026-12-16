package com.mercagestion.dto;

import lombok.Builder;
import java.math.BigDecimal;

@Builder
public record DeudaResponse(Long deudaId, String puestoCodigo, int totalItems, BigDecimal totalImporte) {
}
