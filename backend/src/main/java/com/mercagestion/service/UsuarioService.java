package com.mercagestion.service;

import com.mercagestion.dto.UsuarioRequest;
import com.mercagestion.dto.UsuarioResponse;
import java.util.List;

public interface UsuarioService {

    List<UsuarioResponse> listar();

    UsuarioResponse crear(UsuarioRequest request);

    UsuarioResponse editar(Long id, UsuarioRequest request);
}
