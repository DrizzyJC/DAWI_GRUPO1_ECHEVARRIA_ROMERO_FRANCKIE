package com.mercagestion.mapper;

import com.mercagestion.dto.PuestoResponse;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Socio;

public interface PuestoMapper {

    PuestoResponse toResponse(Puesto puesto);
}
