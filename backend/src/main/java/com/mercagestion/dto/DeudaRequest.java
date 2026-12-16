package com.mercagestion.dto;

import lombok.Builder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

@Builder
public record DeudaRequest(
        @NotNull(message = "Elija el puesto.") Long puestoId,
        LocalDate fechaEmision,
        @Size(max = 200, message = "La observación admite hasta 200 caracteres.") String observacion,
        @NotEmpty(message = "Agregue al menos un ítem a la deuda.") @Valid List<ItemDeudaRequest> items) {
}
