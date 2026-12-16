package com.mercagestion.service;

import com.mercagestion.dto.PageResponse;
import com.mercagestion.dto.SocioRequest;
import com.mercagestion.dto.SocioResponse;
import com.mercagestion.enums.Estado;

public interface SocioService {

    PageResponse<SocioResponse> buscar(String q, Estado estado, int page, int size);

    SocioResponse crear(SocioRequest request);

    SocioResponse editar(Long id, SocioRequest request);
}
