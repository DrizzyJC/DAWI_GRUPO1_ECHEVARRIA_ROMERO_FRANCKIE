package com.mercagestion.dto;

import java.math.BigDecimal;
import java.util.List;

public record DeudaSocioResponse(TitularResponse titular, List<DeudaPuestoResponse> puestos, BigDecimal subtotal) {
}
