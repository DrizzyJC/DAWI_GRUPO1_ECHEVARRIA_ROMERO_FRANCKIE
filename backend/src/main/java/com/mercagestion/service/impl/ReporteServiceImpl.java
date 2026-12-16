package com.mercagestion.service.impl;

import com.mercagestion.dto.ArchivoExportado;
import com.mercagestion.dto.CajaPagoResponse;
import com.mercagestion.dto.DeudaItemReporteResponse;
import com.mercagestion.dto.DeudaPuestoResponse;
import com.mercagestion.dto.DeudaSocioResponse;
import com.mercagestion.dto.ReporteCajaResponse;
import com.mercagestion.dto.ReporteDeudasResponse;
import com.mercagestion.dto.TotalPorMedioResponse;
import com.mercagestion.dto.TotalPorUsuarioResponse;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.Pago;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.EstadoItem;
import com.mercagestion.enums.FormatoExportacion;
import com.mercagestion.enums.MedioPago;
import com.mercagestion.enums.TipoReporte;
import com.mercagestion.exception.SolicitudInvalidaException;
import com.mercagestion.export.ExportadorReporte;
import com.mercagestion.mapper.TitularMapper;
import com.mercagestion.repository.ItemDeudaRepository;
import com.mercagestion.repository.PagoRepository;
import com.mercagestion.service.ReporteService;
import com.mercagestion.util.Dinero;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReporteServiceImpl implements ReporteService {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final PagoRepository pagoRepository;
    private final ItemDeudaRepository itemDeudaRepository;
    private final TitularMapper titularMapper;
    private final List<ExportadorReporte> exportadores;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public ReporteCajaResponse cajaDiario(LocalDate fecha) {
        LocalDate dia = fecha == null ? LocalDate.now(clock) : fecha;
        LocalDateTime desde = dia.atStartOfDay();
        LocalDateTime hasta = dia.plusDays(1).atStartOfDay();

        Map<Long, Integer> itemsPorPago = new HashMap<>();
        for (Object[] fila : pagoRepository.contarItemsPorPago(desde, hasta)) {
            itemsPorPago.put((Long) fila[0], ((Number) fila[1]).intValue());
        }
        List<CajaPagoResponse> pagos = new ArrayList<>();
        for (Pago pago : pagoRepository.listarEntre(desde, hasta)) {
            pagos.add(CajaPagoResponse.builder()
                    .id(pago.getId())
                    .hora(pago.getFechaHora().format(HORA))
                    .titular(titularMapper.desdeSocio(pago.getSocio()).nombre())
                    .medioPago(pago.getMedioPago())
                    .total(pago.getTotal())
                    .cantidadItems(itemsPorPago.getOrDefault(pago.getId(), 0))
                    .usuario(pago.getUsuario().getNombreCompleto())
                    .build());
        }

        List<TotalPorMedioResponse> porMedio = new ArrayList<>();
        for (MedioPago medio : MedioPago.values()) {
            List<CajaPagoResponse> delMedio = pagos.stream().filter(p -> p.medioPago() == medio).toList();
            if (!delMedio.isEmpty()) {
                porMedio.add(new TotalPorMedioResponse(medio, delMedio.size(), sumar(delMedio)));
            }
        }
        List<TotalPorUsuarioResponse> porUsuario = new ArrayList<>();
        for (String usuario : pagos.stream().map(CajaPagoResponse::usuario).distinct().sorted().toList()) {
            List<CajaPagoResponse> delUsuario = pagos.stream().filter(p -> p.usuario().equals(usuario)).toList();
            porUsuario.add(new TotalPorUsuarioResponse(usuario, delUsuario.size(), sumar(delUsuario)));
        }
        return ReporteCajaResponse.builder()
                .fecha(dia)
                .pagos(pagos)
                .porMedioPago(porMedio)
                .porUsuario(porUsuario)
                .cantidadPagos(pagos.size())
                .totalGeneral(sumar(pagos))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ReporteDeudasResponse deudasPorSocio(Long socioId) {
        List<ItemDeuda> pendientes = socioId == null
                ? itemDeudaRepository.listarPorEstado(EstadoItem.PENDIENTE)
                : itemDeudaRepository.listarPorEstadoYSocio(EstadoItem.PENDIENTE, socioId);

        Map<Long, List<ItemDeuda>> porTitular = new LinkedHashMap<>();
        for (ItemDeuda item : pendientes) {
            Socio dueno = item.getDeuda().getPuesto().getSocio();
            porTitular.computeIfAbsent(dueno == null ? 0L : dueno.getId(), clave -> new ArrayList<>()).add(item);
        }
        List<DeudaSocioResponse> socios = new ArrayList<>();
        BigDecimal total = Dinero.cero();
        for (List<ItemDeuda> delTitular : porTitular.values()) {
            DeudaSocioResponse socio = armarSocio(delTitular);
            socios.add(socio);
            total = total.add(socio.subtotal());
        }
        socios.sort(Comparator.comparing((DeudaSocioResponse s) -> s.titular().socioId() == null)
                .thenComparing(s -> s.titular().nombre(), String.CASE_INSENSITIVE_ORDER));
        return ReporteDeudasResponse.builder()
                .generadoEn(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS))
                .socios(socios)
                .cantidadItems(pendientes.size())
                .totalGeneral(total)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ArchivoExportado exportar(TipoReporte tipo, FormatoExportacion formato, LocalDate fecha, Long socioId) {
        ExportadorReporte exportador = exportadores.stream()
                .filter(e -> e.formato() == formato)
                .findFirst()
                .orElseThrow(() -> new SolicitudInvalidaException("El formato pedido no está disponible."));
        return switch (tipo) {
            case CAJA_DIARIO -> {
                ReporteCajaResponse reporte = cajaDiario(fecha);
                yield new ArchivoExportado(exportador.exportarCajaDiario(reporte),
                        tipo.getRuta() + "-" + reporte.fecha() + exportador.extension(), exportador.contentType());
            }
            case DEUDAS_POR_SOCIO -> {
                ReporteDeudasResponse reporte = deudasPorSocio(socioId);
                yield new ArchivoExportado(exportador.exportarDeudasPorSocio(reporte),
                        tipo.getRuta() + "-" + reporte.generadoEn().toLocalDate() + exportador.extension(),
                        exportador.contentType());
            }
        };
    }

    private DeudaSocioResponse armarSocio(List<ItemDeuda> delTitular) {
        Socio dueno = delTitular.get(0).getDeuda().getPuesto().getSocio();
        Map<String, List<ItemDeuda>> porPuesto = new LinkedHashMap<>();
        for (ItemDeuda item : delTitular) {
            porPuesto.computeIfAbsent(item.getDeuda().getPuesto().getCodigo(), codigo -> new ArrayList<>()).add(item);
        }
        List<DeudaPuestoResponse> puestos = new ArrayList<>();
        BigDecimal subtotal = Dinero.cero();
        for (Map.Entry<String, List<ItemDeuda>> entrada : porPuesto.entrySet()) {
            List<DeudaItemReporteResponse> items = new ArrayList<>();
            BigDecimal subtotalPuesto = Dinero.cero();
            for (ItemDeuda item : entrada.getValue()) {
                items.add(DeudaItemReporteResponse.builder()
                        .itemId(item.getId())
                        .motivo(item.getMotivoCobro().getNombre())
                        .descripcion(item.getDescripcion())
                        .fechaEmision(item.getDeuda().getFechaEmision())
                        .importe(item.getImporte())
                        .build());
                subtotalPuesto = subtotalPuesto.add(item.getImporte());
            }
            puestos.add(new DeudaPuestoResponse(entrada.getKey(), items, subtotalPuesto));
            subtotal = subtotal.add(subtotalPuesto);
        }
        puestos.sort(Comparator.comparing(DeudaPuestoResponse::puestoCodigo));
        return new DeudaSocioResponse(titularMapper.desdeSocio(dueno), puestos, subtotal);
    }

    private BigDecimal sumar(List<CajaPagoResponse> pagos) {
        return pagos.stream().map(CajaPagoResponse::total).reduce(Dinero.cero(), BigDecimal::add);
    }
}
