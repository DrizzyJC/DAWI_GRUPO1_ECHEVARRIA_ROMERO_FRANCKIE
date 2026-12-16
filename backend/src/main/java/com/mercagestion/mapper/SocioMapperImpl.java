package com.mercagestion.mapper;

import com.mercagestion.dto.SocioResponse;
import com.mercagestion.entity.Socio;
import org.springframework.stereotype.Component;

@Component
public class SocioMapperImpl implements SocioMapper {

    @Override
    public SocioResponse toResponse(Socio socio, long cantidadPuestos) {
        return SocioResponse.builder()
                .id(socio.getId())
                .dni(socio.getDni())
                .nombres(socio.getNombres())
                .apellidos(socio.getApellidos())
                .telefono(socio.getTelefono())
                .correo(socio.getCorreo())
                .direccion(socio.getDireccion())
                .estado(socio.getEstado())
                .fechaRegistro(socio.getFechaRegistro())
                .cantidadPuestos(cantidadPuestos)
                .build();
    }
}
