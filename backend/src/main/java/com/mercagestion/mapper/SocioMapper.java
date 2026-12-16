package com.mercagestion.mapper;

import com.mercagestion.dto.SocioResponse;
import com.mercagestion.entity.Socio;

public interface SocioMapper {

    SocioResponse toResponse(Socio socio, long cantidadPuestos);
}
