package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.TipoPropietario;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@Builder
public record PuestoRequest(
        @Size(max = 20, message = "El código admite hasta 20 caracteres.")
        @Pattern(regexp = "^$|^[A-Za-z0-9][A-Za-z0-9-]*$",
                message = "El código solo admite letras, números y guion.") String codigo,
        @NotBlank(message = "El sector es obligatorio.")
        @Size(max = 40, message = "El sector admite hasta 40 caracteres.") String sector,
        @Size(max = 60, message = "El rubro admite hasta 60 caracteres.") String rubro,
        @DecimalMin(value = "0.01", message = "El área debe ser mayor que cero.")
        @Digits(integer = 4, fraction = 2, message = "El área admite hasta 4 enteros y 2 decimales.") BigDecimal areaM2,
        Estado estado,
        @NotNull(message = "Indique si el dueño es un socio o la asociación.") TipoPropietario tipoPropietario,
        Long socioId) {
}
