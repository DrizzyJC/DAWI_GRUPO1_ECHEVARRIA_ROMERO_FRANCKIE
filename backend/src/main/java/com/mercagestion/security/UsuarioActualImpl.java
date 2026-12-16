package com.mercagestion.security;

import com.mercagestion.entity.Usuario;
import com.mercagestion.exception.CredencialesInvalidasException;
import com.mercagestion.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UsuarioActualImpl implements UsuarioActual {

    private final UsuarioRepository usuarioRepository;

    @Override
    public Usuario obtener() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !(autenticacion.getPrincipal() instanceof PrincipalUsuario principal)) {
            throw new CredencialesInvalidasException("Debe iniciar sesión para continuar.");
        }
        return usuarioRepository.findById(principal.id())
                .orElseThrow(() -> new CredencialesInvalidasException("La sesión ya no es válida."));
    }
}
