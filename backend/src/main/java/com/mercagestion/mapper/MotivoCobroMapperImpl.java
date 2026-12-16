package com.mercagestion.mapper;

import com.mercagestion.dto.MotivoCobroResponse;
import com.mercagestion.entity.MotivoCobro;
import org.springframework.stereotype.Component;

@Component
public class MotivoCobroMapperImpl implements MotivoCobroMapper {

    @Override
    public MotivoCobroResponse toResponse(MotivoCobro motivo) {
        return MotivoCobroResponse.builder()
                .id(motivo.getId())
                .nombre(motivo.getNombre())
                .descripcion(motivo.getDescripcion())
                .activo(motivo.isActivo())
                .build();
    }
}
