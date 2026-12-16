package com.mercagestion.dto;

import lombok.Builder;
import com.mercagestion.enums.Estado;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Builder
public record SocioRequest(
        @NotBlank(message = "El DNI es obligatorio.")
        @Pattern(regexp = "\\d{8}", message = "El DNI debe tener 8 dígitos.") String dni,
        @NotBlank(message = "Los nombres son obligatorios.")
        @Size(max = 80, message = "Los nombres admiten hasta 80 caracteres.") String nombres,
        @NotBlank(message = "Los apellidos son obligatorios.")
        @Size(max = 80, message = "Los apellidos admiten hasta 80 caracteres.") String apellidos,
        @Pattern(regexp = "^$|^[0-9+() -]{6,15}$", message = "El teléfono no es válido.") String telefono,
        @Email(message = "El correo no tiene un formato válido.")
        @Size(max = 100, message = "El correo admite hasta 100 caracteres.") String correo,
        @Size(max = 150, message = "La dirección admite hasta 150 caracteres.") String direccion,
        Estado estado) {
}
