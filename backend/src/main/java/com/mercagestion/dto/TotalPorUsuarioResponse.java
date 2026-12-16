package com.mercagestion.dto;

import java.math.BigDecimal;

public record TotalPorUsuarioResponse(String usuario, int cantidad, BigDecimal total) {
}
