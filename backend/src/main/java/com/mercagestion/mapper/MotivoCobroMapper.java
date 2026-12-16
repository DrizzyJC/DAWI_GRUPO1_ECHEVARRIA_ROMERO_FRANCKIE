package com.mercagestion.mapper;

import com.mercagestion.dto.MotivoCobroResponse;
import com.mercagestion.entity.MotivoCobro;

public interface MotivoCobroMapper {

    MotivoCobroResponse toResponse(MotivoCobro motivo);
}
