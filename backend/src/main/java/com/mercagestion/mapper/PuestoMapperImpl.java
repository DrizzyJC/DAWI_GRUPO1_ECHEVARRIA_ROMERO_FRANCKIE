package com.mercagestion.mapper;

import com.mercagestion.dto.PuestoResponse;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Socio;
import org.springframework.stereotype.Component;

@Component
public class PuestoMapperImpl implements PuestoMapper {

    @Override
    public PuestoResponse toResponse(Puesto puesto) {
        Socio socio = puesto.getSocio();
        return PuestoResponse.builder()
                .id(puesto.getId())
                .codigo(puesto.getCodigo())
                .sector(puesto.getSector())
                .rubro(puesto.getRubro())
                .areaM2(puesto.getAreaM2())
                .estado(puesto.getEstado())
                .tipoPropietario(puesto.getTipoPropietario())
                .socioId(socio == null ? null : socio.getId())
                .socioNombre(socio == null ? null : socio.getNombres() + " " + socio.getApellidos())
                .socioDni(socio == null ? null : socio.getDni())
                .build();
    }
}
