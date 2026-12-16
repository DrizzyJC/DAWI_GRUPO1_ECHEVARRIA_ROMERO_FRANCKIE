package com.mercagestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mercagestion.dto.ReporteCajaResponse;
import com.mercagestion.dto.ReporteDeudasResponse;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.MotivoCobro;
import com.mercagestion.entity.Pago;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.EstadoItem;
import com.mercagestion.enums.MedioPago;
import com.mercagestion.mapper.TitularMapperImpl;
import com.mercagestion.repository.ItemDeudaRepository;
import com.mercagestion.repository.PagoRepository;
import com.mercagestion.service.impl.ReporteServiceImpl;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReporteServiceImplTest {

    private final PagoRepository pagoRepository = mock(PagoRepository.class);
    private final ItemDeudaRepository itemDeudaRepository = mock(ItemDeudaRepository.class);
    private final ReporteServiceImpl servicio =
            new ReporteServiceImpl(pagoRepository, itemDeudaRepository, new TitularMapperImpl(), List.of(), Datos.RELOJ);

    private final Socio rosa = Datos.socio(1L, "40125874", "Rosa", "Quispe");
    private final Socio julio = Datos.socio(2L, "41876320", "Julio", "Mamani");
    private final MotivoCobro cuota = Datos.motivo(1L, "Cuota ordinaria");

    private Pago pago(long id, int hora, String total, MedioPago medio, Socio socio, boolean cajero) {
        return Pago.builder().id(id).fechaHora(LocalDateTime.of(2026, 3, 10, hora, 15, 30)).total(new BigDecimal(total))
                .medioPago(medio).socio(socio).usuario(cajero ? Datos.cajero() : Datos.administrador()).build();
    }

    @Test
    void laCajaDelDiaTotalizaPorMedioDePagoYPorUsuario() {
        when(pagoRepository.listarEntre(any(), any())).thenReturn(List.of(
                pago(1L, 9, "30.00", MedioPago.EFECTIVO, rosa, true),
                pago(2L, 11, "12.50", MedioPago.BILLETERA, null, true),
                pago(3L, 15, "20.00", MedioPago.EFECTIVO, julio, false)));
        when(pagoRepository.contarItemsPorPago(any(), any())).thenReturn(List.of(
                new Object[] {1L, 2L}, new Object[] {2L, 1L}, new Object[] {3L, 1L}));

        ReporteCajaResponse reporte = servicio.cajaDiario(LocalDate.of(2026, 3, 10));

        assertEquals(3, reporte.cantidadPagos());
        assertEquals(new BigDecimal("62.50"), reporte.totalGeneral());
        assertEquals("09:15:30", reporte.pagos().get(0).hora());
        assertEquals(2, reporte.pagos().get(0).cantidadItems());
        assertEquals("Asociación", reporte.pagos().get(1).titular());
        assertEquals(2, reporte.porMedioPago().size());
        assertEquals(MedioPago.EFECTIVO, reporte.porMedioPago().get(0).medioPago());
        assertEquals(new BigDecimal("50.00"), reporte.porMedioPago().get(0).total());
        assertEquals(new BigDecimal("12.50"), reporte.porMedioPago().get(1).total());
        assertEquals(2, reporte.porUsuario().size());
        assertEquals("Administrador del sistema", reporte.porUsuario().get(0).usuario());
        assertEquals(new BigDecimal("42.50"), reporte.porUsuario().get(1).total());
    }

    @Test
    void unDiaSinPagosDaUnReporteVacio() {
        when(pagoRepository.listarEntre(any(), any())).thenReturn(List.of());
        when(pagoRepository.contarItemsPorPago(any(), any())).thenReturn(List.of());

        ReporteCajaResponse reporte = servicio.cajaDiario(null);

        assertEquals(LocalDate.of(2026, 3, 10), reporte.fecha());
        assertEquals(0, reporte.cantidadPagos());
        assertEquals(new BigDecimal("0.00"), reporte.totalGeneral());
    }

    @Test
    void lasDeudasPendientesSeAgrupanPorSocioYPuesto() {
        Puesto a1 = Datos.puestoDeSocio(1L, "A-001", "Abarrotes", rosa);
        Puesto a2 = Datos.puestoDeSocio(2L, "A-002", "Abarrotes", rosa);
        Puesto c1 = Datos.puestoDeSocio(3L, "C-001", "Carnes", julio);
        Puesto comunal = Datos.puestoDeAsociacion(4L, "P-002", "Pescados");
        when(itemDeudaRepository.listarPorEstado(EstadoItem.PENDIENTE)).thenReturn(List.of(
                Datos.item(1L, comunal, cuota, "5.00", EstadoItem.PENDIENTE),
                Datos.item(2L, a1, cuota, "30.00", EstadoItem.PENDIENTE),
                Datos.item(3L, c1, cuota, "10.00", EstadoItem.PENDIENTE),
                Datos.item(4L, a1, cuota, "15.00", EstadoItem.PENDIENTE),
                Datos.item(5L, a2, cuota, "1.00", EstadoItem.PENDIENTE)));

        ReporteDeudasResponse reporte = servicio.deudasPorSocio(null);

        assertEquals(5, reporte.cantidadItems());
        assertEquals(new BigDecimal("61.00"), reporte.totalGeneral());
        assertEquals(3, reporte.socios().size());
        assertEquals("Julio Mamani", reporte.socios().get(0).titular().nombre());
        assertEquals("Rosa Quispe", reporte.socios().get(1).titular().nombre());
        assertNull(reporte.socios().get(2).titular().socioId());
        assertEquals(new BigDecimal("46.00"), reporte.socios().get(1).subtotal());
        assertEquals(2, reporte.socios().get(1).puestos().size());
        assertEquals("A-001", reporte.socios().get(1).puestos().get(0).puestoCodigo());
        assertEquals(new BigDecimal("45.00"), reporte.socios().get(1).puestos().get(0).subtotal());
    }
}
