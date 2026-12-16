package com.mercagestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mercagestion.dto.MotivoCobroRequest;
import com.mercagestion.dto.MotivoCobroResponse;
import com.mercagestion.entity.MotivoCobro;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.mapper.MotivoCobroMapperImpl;
import com.mercagestion.repository.MotivoCobroRepository;
import com.mercagestion.service.impl.MotivoCobroServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MotivoCobroServiceImplTest {

    private final MotivoCobroRepository repositorio = mock(MotivoCobroRepository.class);
    private final MotivoCobroServiceImpl servicio = new MotivoCobroServiceImpl(repositorio, new MotivoCobroMapperImpl());

    @Test
    void alInicioNoHayMotivosDeCobro() {
        when(repositorio.findAllByOrderByNombreAsc()).thenReturn(List.of());
        assertTrue(servicio.listar(false).isEmpty());
    }

    @Test
    void creaUnMotivoActivo() {
        when(repositorio.existsByNombreIgnoreCase("Cuota ordinaria")).thenReturn(false);
        when(repositorio.save(any(MotivoCobro.class))).thenAnswer(inv -> {
            MotivoCobro motivo = inv.getArgument(0);
            motivo.setId(1L);
            return motivo;
        });

        MotivoCobroResponse respuesta = servicio.crear(new MotivoCobroRequest(" Cuota ordinaria ", null, null));

        assertEquals("Cuota ordinaria", respuesta.nombre());
        assertTrue(respuesta.activo());
    }

    @Test
    void rechazaUnNombreRepetido() {
        when(repositorio.existsByNombreIgnoreCase("Vigilancia")).thenReturn(true);
        assertThrows(ReglaNegocioException.class, () -> servicio.crear(new MotivoCobroRequest("Vigilancia", null, null)));
    }

    @Test
    void desactivaUnMotivo() {
        MotivoCobro motivo = Datos.motivo(3L, "Limpieza");
        when(repositorio.findById(3L)).thenReturn(Optional.of(motivo));
        when(repositorio.existsByNombreIgnoreCaseAndIdNot("Limpieza", 3L)).thenReturn(false);
        when(repositorio.save(any(MotivoCobro.class))).thenAnswer(inv -> inv.getArgument(0));

        MotivoCobroResponse respuesta = servicio.editar(3L, new MotivoCobroRequest("Limpieza", null, false));

        assertEquals(false, respuesta.activo());
    }
}
