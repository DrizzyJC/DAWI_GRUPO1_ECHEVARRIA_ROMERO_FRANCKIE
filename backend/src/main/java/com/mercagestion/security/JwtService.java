package com.mercagestion.security;

import com.mercagestion.entity.Usuario;
import java.util.Optional;

public interface JwtService {

    String generarToken(Usuario usuario);

    Optional<DatosToken> leerToken(String token);
}
