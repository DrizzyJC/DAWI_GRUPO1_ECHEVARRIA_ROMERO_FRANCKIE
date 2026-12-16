package com.mercagestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mercagestion.dto.PagoRequest;
import com.mercagestion.dto.PagoResponse;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.MotivoCobro;
import com.mercagestion.entity.Pago;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.EstadoItem;
import com.mercagestion.enums.MedioPago;
import com.mercagestion.enums.TipoPropietario;
import com.mercagestion.exception.RecursoNoEncontradoException;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.mapper.PagoMapperImpl;
import com.mercagestion.mapper.TitularMapperImpl;
import com.mercagestion.repository.ItemDeudaRepository;
import com.mercagestion.repository.PagoRepository;
import com.mercagestion.security.UsuarioActual;
import com.mercagestion.service.impl.PagoServiceImpl;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PagoServiceImplTest {

    private final PagoRepository pagoRepository = mock(PagoRepository.class);
    private final ItemDeudaRepository itemDeudaRepository = mock(ItemDeudaRepository.class);
    private final UsuarioActual usuarioActual = mock(UsuarioActual.class);
    private final PagoServiceImpl servicio = new PagoServiceImpl(pagoRepository, itemDeudaRepository, usuarioActual,
            new PagoMapperImpl(new TitularMapperImpl()), Datos.RELOJ);

    private final Socio rosa = Datos.socio(1L, "40125874", "Rosa", "Quispe");
    private final Socio julio = Datos.socio(2L, "41876320", "Julio", "Mamani");
    private final MotivoCobro cuota = Datos.motivo(1L, "Cuota ordinaria");
    private final Puesto a1 = Datos.puestoDeSocio(1L, "A-001", "Abarrotes", rosa);
    private final Puesto a2 = Datos.puestoDeSocio(2L, "A-002", "Abarrotes", rosa);
    private final Puesto c1 = Datos.puestoDeSocio(3L, "C-001", "Carnes", julio);

    @BeforeEach
    void preparar() {
        when(usuarioActual.obtener()).thenReturn(Datos.cajero());
        when(pagoRepository.save(any(Pago.class))).thenAnswer(inv -> {
            Pago pago = inv.getArgument(0);
            pago.setId(100L);
            return pago;
        });
    }

    private void existen(ItemDeuda... items) {
        for (ItemDeuda item : items) {
            when(itemDeudaRepository.buscarConDetalle(List.of(item.getId()))).thenReturn(List.of(item));
        }
        List<Long> ids = java.util.Arrays.stream(items).map(ItemDeuda::getId).toList();
        when(itemDeudaRepository.buscarConDetalle(ids)).thenReturn(List.of(items));
    }

    private PagoRequest pedido(MedioPago medio, Long... ids) {
        return new PagoRequest(List.of(ids), medio, null);
    }

    @Test
    void pagaUnItemPorSuImporteCompleto() {
        ItemDeuda item = Datos.item(1L, a1, cuota, "30.00", EstadoItem.PENDIENTE);
        existen(item);

        PagoResponse pago = servicio.registrarPago(pedido(MedioPago.EFECTIVO, 1L));

        assertEquals(new BigDecimal("30.00"), pago.total());
        assertEquals(EstadoItem.PAGADO, item.getEstado());
        assertEquals("Cajero de turno", pago.usuario());
        assertEquals(1, pago.detalle().size());
        assertEquals(new BigDecimal("30.00"), pago.detalle().get(0).importePagado());
        assertEquals(LocalDateTime.of(2026, 3, 10, 10, 0), pago.fechaHora());
    }

    @Test
    void unPagoPuedeCubrirVariosItemsDelMismoSocio() {
        ItemDeuda uno = Datos.item(1L, a1, cuota, "30.00", EstadoItem.PENDIENTE);
        ItemDeuda dos = Datos.item(2L, a2, cuota, "12.50", EstadoItem.PENDIENTE);
        ItemDeuda tres = Datos.item(3L, a1, cuota, "7.25", EstadoItem.PENDIENTE);
        existen(uno, dos, tres);

        PagoResponse pago = servicio.registrarPago(
                new PagoRequest(List.of(1L, 2L, 3L), MedioPago.BILLETERA, " OP-123 "));

        assertEquals(new BigDecimal("49.75"), pago.total());
        assertEquals("OP-123", pago.nroOperacion());
        assertEquals(3, pago.detalle().size());
        assertEquals(new BigDecimal("30.00"), pago.detalle().get(0).importePagado());
        assertEquals(new BigDecimal("12.50"), pago.detalle().get(1).importePagado());
        assertEquals(new BigDecimal("7.25"), pago.detalle().get(2).importePagado());
        assertEquals(1L, pago.titular().socioId());
        assertEquals(EstadoItem.PAGADO, uno.getEstado());
        assertEquals(EstadoItem.PAGADO, dos.getEstado());
        assertEquals(EstadoItem.PAGADO, tres.getEstado());
    }

    @Test
    void unItemYaPagadoNoSePuedePagarDeNuevo() {
        ItemDeuda item = Datos.item(1L, a1, cuota, "30.00", EstadoItem.PAGADO);
        existen(item);

        assertThrows(ReglaNegocioException.class, () -> servicio.registrarPago(pedido(MedioPago.EFECTIVO, 1L)));
        verify(pagoRepository, never()).save(any(Pago.class));
    }

    @Test
    void unItemAnuladoNoSePuedePagar() {
        ItemDeuda item = Datos.item(1L, a1, cuota, "30.00", EstadoItem.ANULADO);
        existen(item);
        assertThrows(ReglaNegocioException.class, () -> servicio.registrarPago(pedido(MedioPago.EFECTIVO, 1L)));
    }

    @Test
    void itemsDeTitularesDistintosNoSePuedenPagarJuntos() {
        ItemDeuda deRosa = Datos.item(1L, a1, cuota, "30.00", EstadoItem.PENDIENTE);
        ItemDeuda deJulio = Datos.item(2L, c1, cuota, "30.00", EstadoItem.PENDIENTE);
        existen(deRosa, deJulio);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> servicio.registrarPago(pedido(MedioPago.EFECTIVO, 1L, 2L)));

        assertTrue(error.getMessage().contains("RN-06"));
        assertEquals(EstadoItem.PENDIENTE, deRosa.getEstado());
        assertEquals(EstadoItem.PENDIENTE, deJulio.getEstado());
    }

    @Test
    void losItemsDeLaAsociacionSePagaranAnombreDeLaAsociacion() {
        Puesto comunal = Puesto.builder().id(9L).codigo("A-004").sector("Abarrotes").tipoPropietario(TipoPropietario.ASOCIACION)
                .estado(com.mercagestion.enums.Estado.ACTIVO).build();
        ItemDeuda item = Datos.item(1L, comunal, cuota, "50.00", EstadoItem.PENDIENTE);
        existen(item);

        PagoResponse pago = servicio.registrarPago(pedido(MedioPago.TRANSFERENCIA, 1L));

        assertEquals(TipoPropietario.ASOCIACION, pago.titular().tipo());
        assertNull(pago.titular().socioId());
    }

    @Test
    void unItemQueNoExisteSeInforma() {
        when(itemDeudaRepository.buscarConDetalle(List.of(77L))).thenReturn(List.of());
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.registrarPago(pedido(MedioPago.EFECTIVO, 77L)));
    }

    @Test
    void losItemsRepetidosEnLaSolicitudSeCobranUnaSolaVez() {
        ItemDeuda item = Datos.item(1L, a1, cuota, "30.00", EstadoItem.PENDIENTE);
        existen(item);

        PagoResponse pago = servicio.registrarPago(new PagoRequest(List.of(1L, 1L), MedioPago.EFECTIVO, null));

        assertEquals(new BigDecimal("30.00"), pago.total());
        assertEquals(1, pago.detalle().size());
        assertTrue(pago.nroOperacion() == null);
    }
}
