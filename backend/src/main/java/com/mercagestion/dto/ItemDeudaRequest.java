package com.mercagestion.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ItemDeudaRequest(
        @NotNull(message = "Elija el motivo de cobro de cada ítem.") Long motivoCobroId,
        @Size(max = 150, message = "La descripción admite hasta 150 caracteres.") String descripcion,
        @NotNull(message = "El importe es obligatorio.")
        @DecimalMin(value = "0.01", message = "El importe debe ser mayor que cero.")
        @Digits(integer = 8, fraction = 2, message = "El importe admite como máximo dos decimales.") BigDecimal importe) {
}
