package com.mercagestion.service;

import com.mercagestion.dto.PageResponse;
import com.mercagestion.dto.PuestoRequest;
import com.mercagestion.dto.PuestoResponse;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.TipoPropietario;

public interface PuestoService {

    PageResponse<PuestoResponse> buscar(String q, Long socioId, TipoPropietario tipo, Estado estado, int page, int size);

    PuestoResponse crear(PuestoRequest request);

    PuestoResponse editar(Long id, PuestoRequest request);
}
