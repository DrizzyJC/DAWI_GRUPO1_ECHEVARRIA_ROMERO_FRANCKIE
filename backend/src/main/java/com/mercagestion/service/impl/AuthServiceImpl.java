package com.mercagestion.service.impl;

import com.mercagestion.dto.CambioPasswordRequest;
import com.mercagestion.dto.LoginRequest;
import com.mercagestion.dto.LoginResponse;
import com.mercagestion.entity.Usuario;
import com.mercagestion.exception.CredencialesInvalidasException;
import com.mercagestion.exception.SolicitudInvalidaException;
import com.mercagestion.repository.UsuarioRepository;
import com.mercagestion.security.JwtService;
import com.mercagestion.security.UsuarioActual;
import com.mercagestion.service.AuthService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String MENSAJE_CREDENCIALES = "Usuario o contraseña incorrectos.";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UsuarioActual usuarioActual;

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim().toLowerCase(Locale.ROOT);
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new CredencialesInvalidasException(MENSAJE_CREDENCIALES));
        if (!passwordEncoder.matches(request.password(), usuario.getPasswordHash())) {
            throw new CredencialesInvalidasException(MENSAJE_CREDENCIALES);
        }
        if (!usuario.isActivo()) {
            throw new CredencialesInvalidasException("El usuario está desactivado. Consulte con el administrador.");
        }
        return LoginResponse.builder()
                .token(jwtService.generarToken(usuario))
                .username(usuario.getUsername())
                .nombreCompleto(usuario.getNombreCompleto())
                .rol(usuario.getRol().getNombre())
                .build();
    }

    @Override
    @Transactional
    public void cambiarPassword(CambioPasswordRequest request) {
        Usuario usuario = usuarioActual.obtener();
        if (!passwordEncoder.matches(request.actual(), usuario.getPasswordHash())) {
            throw new SolicitudInvalidaException("La contraseña actual no es correcta.");
        }
        usuario.setPasswordHash(passwordEncoder.encode(request.nueva()));
        usuarioRepository.save(usuario);
    }
}
