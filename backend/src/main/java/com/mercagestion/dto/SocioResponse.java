package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.Estado;
import java.time.LocalDateTime;

@Builder
public record SocioResponse(
        Long id,
        String dni,
        String nombres,
        String apellidos,
        String telefono,
        String correo,
        String direccion,
        Estado estado,
        LocalDateTime fechaRegistro,
        long cantidadPuestos) {
}
