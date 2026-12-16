package com.mercagestion.service.impl;

import com.mercagestion.dto.UsuarioRequest;
import com.mercagestion.dto.UsuarioResponse;
import com.mercagestion.entity.Rol;
import com.mercagestion.entity.Usuario;
import com.mercagestion.enums.NombreRol;
import com.mercagestion.exception.RecursoNoEncontradoException;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.exception.SolicitudInvalidaException;
import com.mercagestion.mapper.UsuarioMapper;
import com.mercagestion.repository.RolRepository;
import com.mercagestion.repository.UsuarioRepository;
import com.mercagestion.security.UsuarioActual;
import com.mercagestion.service.UsuarioService;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioActual usuarioActual;
    private final UsuarioMapper usuarioMapper;

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByOrderByNombreCompletoAsc().stream().map(usuarioMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public UsuarioResponse crear(UsuarioRequest request) {
        String username = request.username().trim().toLowerCase(Locale.ROOT);
        if (request.password() == null || request.password().isBlank()) {
            throw new SolicitudInvalidaException("La contraseña es obligatoria.");
        }
        if (usuarioRepository.existsByUsername(username)) {
            throw new ReglaNegocioException("Ya existe el usuario «" + username + "».");
        }
        Usuario usuario = Usuario.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(request.password()))
                .nombreCompleto(request.nombreCompleto().trim())
                .activo(true)
                .rol(buscarRol(request.rol()))
                .build();
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponse editar(Long id, UsuarioRequest request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario no existe."));
        boolean esElMismo = usuario.getId().equals(usuarioActual.obtener().getId());
        if (esElMismo && Boolean.FALSE.equals(request.activo())) {
            throw new ReglaNegocioException("No puede desactivar su propio usuario.");
        }
        if (esElMismo && request.rol() != NombreRol.ADMINISTRADOR) {
            throw new ReglaNegocioException("No puede quitarse a sí mismo el rol de administrador.");
        }
        usuario.setNombreCompleto(request.nombreCompleto().trim());
        usuario.setRol(buscarRol(request.rol()));
        if (request.activo() != null) {
            usuario.setActivo(request.activo());
        }
        if (request.password() != null && !request.password().isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    private Rol buscarRol(NombreRol nombre) {
        return rolRepository.findByNombre(nombre)
                .orElseThrow(() -> new SolicitudInvalidaException("El rol " + nombre + " no está configurado en la base de datos."));
    }
}
