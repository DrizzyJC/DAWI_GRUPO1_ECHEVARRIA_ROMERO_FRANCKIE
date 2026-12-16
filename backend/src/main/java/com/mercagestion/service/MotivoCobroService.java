package com.mercagestion.service;

import com.mercagestion.dto.MotivoCobroRequest;
import com.mercagestion.dto.MotivoCobroResponse;
import java.util.List;

public interface MotivoCobroService {

    List<MotivoCobroResponse> listar(boolean soloActivos);

    MotivoCobroResponse crear(MotivoCobroRequest request);

    MotivoCobroResponse editar(Long id, MotivoCobroRequest request);
}
