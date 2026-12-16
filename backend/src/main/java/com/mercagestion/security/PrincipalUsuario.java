package com.mercagestion.security;

import com.mercagestion.enums.NombreRol;

public record PrincipalUsuario(Long id, String username, NombreRol rol) {
}
