package com.mercagestion.security;

import com.mercagestion.entity.Usuario;
import com.mercagestion.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String cabecera = request.getHeader("Authorization");
        if (cabecera != null && cabecera.startsWith(PREFIJO)) {
            jwtService.leerToken(cabecera.substring(PREFIJO.length()))
                    .flatMap(datos -> usuarioRepository.findByUsername(datos.username()))
                    .filter(Usuario::isActivo)
                    .ifPresent(this::autenticar);
        }
        filterChain.doFilter(request, response);
    }

    private void autenticar(Usuario usuario) {
        PrincipalUsuario principal = new PrincipalUsuario(usuario.getId(), usuario.getUsername(), usuario.getRol().getNombre());
        UsernamePasswordAuthenticationToken autenticacion = new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + principal.rol().name())));
        SecurityContextHolder.getContext().setAuthentication(autenticacion);
    }
}
