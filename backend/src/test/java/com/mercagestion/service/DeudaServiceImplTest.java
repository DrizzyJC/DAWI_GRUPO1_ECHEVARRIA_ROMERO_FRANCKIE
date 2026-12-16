package com.mercagestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mercagestion.dto.DeudaRequest;
import com.mercagestion.dto.DeudaResponse;
import com.mercagestion.dto.EstadoCuentaResponse;
import com.mercagestion.dto.ItemDeudaRequest;
import com.mercagestion.dto.ItemDeudaResponse;
import com.mercagestion.entity.Deuda;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.MotivoCobro;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.EstadoItem;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.mapper.DeudaMapperImpl;
import com.mercagestion.mapper.TitularMapperImpl;
import com.mercagestion.repository.DeudaRepository;
import com.mercagestion.repository.ItemDeudaRepository;
import com.mercagestion.repository.MotivoCobroRepository;
import com.mercagestion.repository.PagoRepository;
import com.mercagestion.repository.PuestoRepository;
import com.mercagestion.repository.SocioRepository;
import com.mercagestion.security.UsuarioActual;
import com.mercagestion.service.impl.DeudaServiceImpl;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DeudaServiceImplTest {

    private final DeudaRepository deudaRepository = mock(DeudaRepository.class);
    private final ItemDeudaRepository itemDeudaRepository = mock(ItemDeudaRepository.class);
    private final PuestoRepository puestoRepository = mock(PuestoRepository.class);
    private final MotivoCobroRepository motivoCobroRepository = mock(MotivoCobroRepository.class);
    private final SocioRepository socioRepository = mock(SocioRepository.class);
    private final PagoRepository pagoRepository = mock(PagoRepository.class);
    private final UsuarioActual usuarioActual = mock(UsuarioActual.class);
    private final DeudaServiceImpl servicio = new DeudaServiceImpl(deudaRepository, itemDeudaRepository, puestoRepository,
            motivoCobroRepository, socioRepository, pagoRepository, usuarioActual, new DeudaMapperImpl(),
            new TitularMapperImpl(), Datos.RELOJ);

    private final Socio rosa = Datos.socio(1L, "40125874", "Rosa", "Quispe");
    private final Puesto puesto = Datos.puestoDeSocio(1L, "A-001", "Abarrotes", rosa);

    @BeforeEach
    void preparar() {
        when(usuarioActual.obtener()).thenReturn(Datos.administrador());
        when(puestoRepository.findById(1L)).thenReturn(Optional.of(puesto));
        when(deudaRepository.save(any(Deuda.class))).thenAnswer(inv -> {
            Deuda deuda = inv.getArgument(0);
            deuda.setId(20L);
            return deuda;
        });
    }

    @Test
    void unaDeudaConTresMotivosCreaTresItemsPendientes() {
        List<ItemDeudaRequest> pedidos = new ArrayList<>();
        for (long id = 1; id <= 3; id++) {
            when(motivoCobroRepository.findById(id)).thenReturn(Optional.of(Datos.motivo(id, "Motivo " + id)));
            pedidos.add(new ItemDeudaRequest(id, null, new BigDecimal("10.5")));
        }

        DeudaResponse respuesta = servicio.crear(new DeudaRequest(1L, null, null, pedidos));

        assertEquals(3, respuesta.totalItems());
        assertEquals(new BigDecimal("31.50"), respuesta.totalImporte());
        assertEquals("A-001", respuesta.puestoCodigo());
    }

    @Test
    void unPuestoInactivoNoRecibeDeudas() {
        puesto.setEstado(Estado.INACTIVO);
        DeudaRequest pedido = new DeudaRequest(1L, null, null, List.of(new ItemDeudaRequest(1L, null, BigDecimal.TEN)));
        assertThrows(ReglaNegocioException.class, () -> servicio.crear(pedido));
        verify(deudaRepository, never()).save(any(Deuda.class));
    }

    @Test
    void unMotivoDesactivadoNoSePuedeUsar() {
        MotivoCobro motivo = Datos.motivo(1L, "Vigilancia");
        motivo.setActivo(false);
        when(motivoCobroRepository.findById(1L)).thenReturn(Optional.of(motivo));
        DeudaRequest pedido = new DeudaRequest(1L, null, null, List.of(new ItemDeudaRequest(1L, null, BigDecimal.TEN)));
        assertThrows(ReglaNegocioException.class, () -> servicio.crear(pedido));
    }

    @Test
    void anulaUnItemPendiente() {
        ItemDeuda item = Datos.item(5L, puesto, Datos.motivo(1L, "Cuota"), "30.00", EstadoItem.PENDIENTE);
        when(itemDeudaRepository.buscarConDetalle(List.of(5L))).thenReturn(List.of(item));

        ItemDeudaResponse respuesta = servicio.anularItem(5L);

        assertEquals(EstadoItem.ANULADO, respuesta.estado());
        verify(itemDeudaRepository).save(item);
    }

    @Test
    void noSeAnulaUnItemYaPagado() {
        ItemDeuda item = Datos.item(6L, puesto, Datos.motivo(1L, "Cuota"), "30.00", EstadoItem.PAGADO);
        when(itemDeudaRepository.buscarConDetalle(List.of(6L))).thenReturn(List.of(item));

        assertThrows(ReglaNegocioException.class, () -> servicio.anularItem(6L));
        verify(itemDeudaRepository, never()).save(any(ItemDeuda.class));
    }

    @Test
    void elEstadoDeCuentaSumaPendienteYPagado() {
        var cuota = Datos.motivo(1L, "Cuota");
        List<ItemDeuda> items = List.of(
                Datos.item(1L, puesto, cuota, "30.00", EstadoItem.PENDIENTE),
                Datos.item(2L, puesto, cuota, "20.00", EstadoItem.PAGADO),
                Datos.item(3L, puesto, cuota, "10.00", EstadoItem.ANULADO));
        when(socioRepository.findById(1L)).thenReturn(Optional.of(rosa));
        when(itemDeudaRepository.estadoCuentaSocio(1L)).thenReturn(items);
        when(pagoRepository.buscarPagosDeItems(any())).thenReturn(List.<Object[]>of(new Object[] {2L, 99L}));

        EstadoCuentaResponse cuenta = servicio.estadoCuentaSocio(1L);

        assertEquals(new BigDecimal("30.00"), cuenta.totalPendiente());
        assertEquals(new BigDecimal("20.00"), cuenta.totalPagado());
        assertEquals(3, cuenta.items().size());
        assertEquals(99L, cuenta.items().get(1).pagoId());
        assertEquals("Rosa Quispe", cuenta.titular().nombre());
    }
}
