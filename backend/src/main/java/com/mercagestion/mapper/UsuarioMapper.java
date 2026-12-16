package com.mercagestion.mapper;

import com.mercagestion.dto.UsuarioResponse;
import com.mercagestion.entity.Usuario;

public interface UsuarioMapper {

    UsuarioResponse toResponse(Usuario usuario);
}
