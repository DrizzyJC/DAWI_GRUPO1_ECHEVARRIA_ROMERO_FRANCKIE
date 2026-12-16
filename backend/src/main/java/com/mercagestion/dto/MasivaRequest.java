package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.FiltroMasivo;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Builder
public record MasivaRequest(
        @NotNull(message = "Elija el motivo de cobro.") Long motivoCobroId,
        @NotNull(message = "El importe es obligatorio.")
        @DecimalMin(value = "0.01", message = "El importe debe ser mayor que cero.")
        @Digits(integer = 8, fraction = 2, message = "El importe admite como máximo dos decimales.") BigDecimal importe,
        @Size(max = 150, message = "La descripción admite hasta 150 caracteres.") String descripcion,
        LocalDate fechaEmision,
        @NotNull(message = "Elija a qué puestos se aplicará el cargo.") FiltroMasivo filtro,
        String sector,
        Long socioId,
        List<Long> puestoIds) {
}
