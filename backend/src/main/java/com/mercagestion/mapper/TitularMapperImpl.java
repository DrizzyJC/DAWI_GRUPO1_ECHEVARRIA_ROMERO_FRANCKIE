package com.mercagestion.mapper;

import com.mercagestion.dto.TitularResponse;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.TipoPropietario;
import org.springframework.stereotype.Component;

@Component
public class TitularMapperImpl implements TitularMapper {


    @Override
    public TitularResponse desdeSocio(Socio socio) {
        if (socio == null) {
            return TitularResponse.builder()
                    .tipo(TipoPropietario.ASOCIACION)
                    .socioId(null)
                    .nombre(NOMBRE_ASOCIACION)
                    .dni(null)
                    .build();
        }
        return TitularResponse.builder()
                .tipo(TipoPropietario.SOCIO)
                .socioId(socio.getId())
                .nombre(nombreCompleto(socio))
                .dni(socio.getDni())
                .build();
    }

    @Override
    public String nombreCompleto(Socio socio) {
        return socio.getNombres() + " " + socio.getApellidos();
    }
}
