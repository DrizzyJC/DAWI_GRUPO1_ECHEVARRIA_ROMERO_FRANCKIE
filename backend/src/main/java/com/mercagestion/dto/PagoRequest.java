package com.mercagestion.dto;

import com.mercagestion.enums.MedioPago;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PagoRequest(
        @NotEmpty(message = "Seleccione al menos un ítem para pagar.") List<@NotNull(message = "Hay un ítem sin identificar.") Long> itemIds,
        @NotNull(message = "Elija el medio de pago.") MedioPago medioPago,
        @Size(max = 30, message = "El número de operación admite hasta 30 caracteres.") String nroOperacion) {
}
