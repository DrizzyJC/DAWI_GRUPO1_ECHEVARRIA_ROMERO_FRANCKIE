package com.mercagestion.dto;

import com.mercagestion.enums.MedioPago;
import java.math.BigDecimal;

public record TotalPorMedioResponse(MedioPago medioPago, int cantidad, BigDecimal total) {
}
