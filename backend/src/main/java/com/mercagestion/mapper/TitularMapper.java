package com.mercagestion.mapper;

import com.mercagestion.dto.TitularResponse;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.TipoPropietario;

public interface TitularMapper {

    public static final String NOMBRE_ASOCIACION = "Asociación";
    TitularResponse desdeSocio(Socio socio);
    String nombreCompleto(Socio socio);
}
