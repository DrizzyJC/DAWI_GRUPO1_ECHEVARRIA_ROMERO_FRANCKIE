package com.mercagestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mercagestion.dto.SocioRequest;
import com.mercagestion.dto.SocioResponse;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.Estado;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.mapper.SocioMapperImpl;
import com.mercagestion.repository.PuestoRepository;
import com.mercagestion.repository.SocioRepository;
import com.mercagestion.service.impl.SocioServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SocioServiceImplTest {

    private final SocioRepository socioRepository = mock(SocioRepository.class);
    private final PuestoRepository puestoRepository = mock(PuestoRepository.class);
    private final SocioServiceImpl servicio =
            new SocioServiceImpl(socioRepository, puestoRepository, new SocioMapperImpl(), Datos.RELOJ);

    @Test
    void registraUnSocioNuevoComoActivo() {
        when(socioRepository.existsByDni("40125874")).thenReturn(false);
        when(socioRepository.save(any(Socio.class))).thenAnswer(inv -> {
            Socio socio = inv.getArgument(0);
            socio.setId(1L);
            return socio;
        });

        SocioResponse respuesta = servicio.crear(new SocioRequest("40125874", " Rosa ", "Quispe", null, "", null, null));

        assertEquals(1L, respuesta.id());
        assertEquals("Rosa", respuesta.nombres());
        assertEquals(Estado.ACTIVO, respuesta.estado());
        assertEquals(0, respuesta.cantidadPuestos());
        assertEquals(null, respuesta.correo());
    }

    @Test
    void rechazaUnDniQueYaExiste() {
        when(socioRepository.existsByDni("40125874")).thenReturn(true);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> servicio.crear(new SocioRequest("40125874", "Ana", "Repetida", null, null, null, null)));

        assertTrue(error.getMessage().contains("40125874"));
        verify(socioRepository, never()).save(any(Socio.class));
    }

    @Test
    void desactivaAUnSocioSinEliminarlo() {
        Socio socio = Datos.socio(5L, "10873345", "Marlene", "Ramos");
        when(socioRepository.findById(5L)).thenReturn(Optional.of(socio));
        when(socioRepository.existsByDniAndIdNot("10873345", 5L)).thenReturn(false);
        when(socioRepository.save(any(Socio.class))).thenAnswer(inv -> inv.getArgument(0));
        when(puestoRepository.contarPorSocios(any())).thenReturn(List.of());

        SocioResponse respuesta = servicio.editar(5L,
                new SocioRequest("10873345", "Marlene", "Ramos", null, null, null, Estado.INACTIVO));

        assertEquals(Estado.INACTIVO, respuesta.estado());
    }
}
