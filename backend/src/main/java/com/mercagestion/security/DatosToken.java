package com.mercagestion.security;

import com.mercagestion.enums.NombreRol;

public record DatosToken(String username, NombreRol rol) {
}
