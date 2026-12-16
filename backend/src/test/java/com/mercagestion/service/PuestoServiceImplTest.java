package com.mercagestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mercagestion.dto.PuestoRequest;
import com.mercagestion.dto.PuestoResponse;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.TipoPropietario;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.exception.SolicitudInvalidaException;
import com.mercagestion.mapper.PuestoMapperImpl;
import com.mercagestion.repository.PuestoRepository;
import com.mercagestion.repository.SocioRepository;
import com.mercagestion.service.impl.PuestoServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PuestoServiceImplTest {

    private final PuestoRepository puestoRepository = mock(PuestoRepository.class);
    private final SocioRepository socioRepository = mock(SocioRepository.class);
    private final PuestoServiceImpl servicio = new PuestoServiceImpl(puestoRepository, socioRepository, new PuestoMapperImpl());
    private final Socio socio = Datos.socio(1L, "40125874", "Rosa", "Quispe");

    @BeforeEach
    void guardarTalCual() {
        when(socioRepository.findById(1L)).thenReturn(Optional.of(socio));
        when(puestoRepository.save(any(Puesto.class))).thenAnswer(inv -> {
            Puesto puesto = inv.getArgument(0);
            puesto.setId(10L);
            return puesto;
        });
    }

    @Test
    void unPuestoDeSocioSinSocioSeRechaza() {
        PuestoRequest pedido = new PuestoRequest(null, "Frutas", null, null, null, TipoPropietario.SOCIO, null);
        assertThrows(SolicitudInvalidaException.class, () -> servicio.crear(pedido));
    }

    @Test
    void unPuestoDeLaAsociacionConSocioSeRechaza() {
        PuestoRequest pedido = new PuestoRequest(null, "Frutas", null, null, null, TipoPropietario.ASOCIACION, 1L);
        assertThrows(SolicitudInvalidaException.class, () -> servicio.crear(pedido));
    }

    @Test
    void unSocioPuedeTenerVariosPuestos() {
        for (String codigo : List.of("F-001", "F-002", "F-003")) {
            PuestoResponse respuesta = servicio.crear(
                    new PuestoRequest(codigo, "Frutas", null, null, null, TipoPropietario.SOCIO, 1L));
            assertEquals(1L, respuesta.socioId());
            assertEquals(codigo, respuesta.codigo());
        }
    }

    @Test
    void sinCodigoSeAsignaElSiguienteCorrelativoDelSector() {
        when(puestoRepository.codigosConPrefijo("A-%")).thenReturn(List.of("A-001", "A-009", "A-ZZZ"));

        PuestoResponse respuesta = servicio.crear(
                new PuestoRequest(null, "Abarrotes", "Bodega", null, null, TipoPropietario.SOCIO, 1L));

        assertEquals("A-010", respuesta.codigo());
    }

    @Test
    void rechazaUnCodigoRepetido() {
        when(puestoRepository.existsByCodigo("F-001")).thenReturn(true);
        PuestoRequest pedido = new PuestoRequest("f-001", "Frutas", null, null, null, TipoPropietario.SOCIO, 1L);
        assertThrows(ReglaNegocioException.class, () -> servicio.crear(pedido));
    }
}
