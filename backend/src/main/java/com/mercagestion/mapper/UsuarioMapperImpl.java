package com.mercagestion.mapper;

import com.mercagestion.dto.UsuarioResponse;
import com.mercagestion.entity.Usuario;
import org.springframework.stereotype.Component;

@Component
public class UsuarioMapperImpl implements UsuarioMapper {

    @Override
    public UsuarioResponse toResponse(Usuario usuario) {
        return UsuarioResponse.builder()
                .id(usuario.getId())
                .username(usuario.getUsername())
                .nombreCompleto(usuario.getNombreCompleto())
                .activo(usuario.isActivo())
                .rol(usuario.getRol().getNombre())
                .build();
    }
}
