package com.mercagestion.dto;

import java.math.BigDecimal;
import java.util.List;

public record DeudaPuestoResponse(String puestoCodigo, List<DeudaItemReporteResponse> items, BigDecimal subtotal) {
}
