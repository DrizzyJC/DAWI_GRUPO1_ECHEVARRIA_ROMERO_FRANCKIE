package com.mercagestion.service.impl;

import com.mercagestion.dto.DeudaRequest;
import com.mercagestion.dto.DeudaResponse;
import com.mercagestion.dto.EstadoCuentaResponse;
import com.mercagestion.dto.ItemDeudaRequest;
import com.mercagestion.dto.ItemDeudaResponse;
import com.mercagestion.dto.TitularResponse;
import com.mercagestion.entity.Deuda;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.MotivoCobro;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.EstadoItem;
import com.mercagestion.enums.TipoPropietario;
import com.mercagestion.exception.RecursoNoEncontradoException;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.exception.SolicitudInvalidaException;
import com.mercagestion.mapper.DeudaMapper;
import com.mercagestion.mapper.TitularMapper;
import com.mercagestion.repository.DeudaRepository;
import com.mercagestion.repository.ItemDeudaRepository;
import com.mercagestion.repository.MotivoCobroRepository;
import com.mercagestion.repository.PagoRepository;
import com.mercagestion.repository.PuestoRepository;
import com.mercagestion.repository.SocioRepository;
import com.mercagestion.security.UsuarioActual;
import com.mercagestion.service.DeudaService;
import com.mercagestion.util.Dinero;
import com.mercagestion.util.Texto;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeudaServiceImpl implements DeudaService {

    private final DeudaRepository deudaRepository;
    private final ItemDeudaRepository itemDeudaRepository;
    private final PuestoRepository puestoRepository;
    private final MotivoCobroRepository motivoCobroRepository;
    private final SocioRepository socioRepository;
    private final PagoRepository pagoRepository;
    private final UsuarioActual usuarioActual;
    private final DeudaMapper deudaMapper;
    private final TitularMapper titularMapper;
    private final Clock clock;

    @Override
    @Transactional
    public DeudaResponse crear(DeudaRequest request) {
        Puesto puesto = puestoRepository.findById(request.puestoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("El puesto indicado no existe."));
        if (puesto.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException("El puesto " + puesto.getCodigo() + " está inactivo. Actívelo para generarle deudas.");
        }
        Deuda deuda = Deuda.builder()
                .puesto(puesto)
                .fechaEmision(request.fechaEmision() == null ? LocalDate.now(clock) : request.fechaEmision())
                .observacion(Texto.vacioANulo(request.observacion()))
                .usuario(usuarioActual.obtener())
                .build();
        BigDecimal total = Dinero.cero();
        List<ItemDeudaRequest> pedidos = request.items();
        for (int i = 0; i < pedidos.size(); i++) {
            ItemDeudaRequest pedido = pedidos.get(i);
            String etiqueta = "Ítem " + (i + 1);
            MotivoCobro motivo = motivoCobroRepository.findById(pedido.motivoCobroId())
                    .orElseThrow(() -> new SolicitudInvalidaException(etiqueta + ": el motivo de cobro no existe."));
            if (!motivo.isActivo()) {
                throw new ReglaNegocioException(etiqueta + ": el motivo «" + motivo.getNombre() + "» está desactivado.");
            }
            BigDecimal importe = Dinero.escala(pedido.importe());
            deuda.agregarItem(ItemDeuda.builder()
                    .motivoCobro(motivo)
                    .descripcion(Texto.vacioANulo(pedido.descripcion()))
                    .importe(importe)
                    .build());
            total = total.add(importe);
        }
        Deuda guardada = deudaRepository.save(deuda);
        return DeudaResponse.builder()
                .deudaId(guardada.getId())
                .puestoCodigo(puesto.getCodigo())
                .totalItems(pedidos.size())
                .totalImporte(total)
                .build();
    }

    @Override
    @Transactional
    public ItemDeudaResponse anularItem(Long itemId) {
        ItemDeuda item = itemDeudaRepository.buscarConDetalle(List.of(itemId)).stream().findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("El ítem no existe."));
        if (item.getEstado() != EstadoItem.PENDIENTE) {
            throw new ReglaNegocioException("Solo se pueden anular ítems pendientes; este ítem está "
                    + item.getEstado().name().toLowerCase(Locale.ROOT) + " (RN-14).");
        }
        item.setEstado(EstadoItem.ANULADO);
        itemDeudaRepository.save(item);
        return deudaMapper.toItemResponse(item, null);
    }

    @Override
    @Transactional(readOnly = true)
    public EstadoCuentaResponse estadoCuentaSocio(Long socioId) {
        Socio socio = socioRepository.findById(socioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El socio no existe."));
        return armarEstadoCuenta(titularMapper.desdeSocio(socio), itemDeudaRepository.estadoCuentaSocio(socioId));
    }

    @Override
    @Transactional(readOnly = true)
    public EstadoCuentaResponse estadoCuentaAsociacion() {
        return armarEstadoCuenta(titularMapper.desdeSocio(null),
                itemDeudaRepository.estadoCuentaPorTipo(TipoPropietario.ASOCIACION));
    }

    private EstadoCuentaResponse armarEstadoCuenta(TitularResponse titular, List<ItemDeuda> items) {
        Map<Long, Long> pagoPorItem = new HashMap<>();
        if (!items.isEmpty()) {
            List<Long> ids = items.stream().map(ItemDeuda::getId).toList();
            for (Object[] fila : pagoRepository.buscarPagosDeItems(ids)) {
                pagoPorItem.put((Long) fila[0], (Long) fila[1]);
            }
        }
        BigDecimal pendiente = Dinero.cero();
        BigDecimal pagado = Dinero.cero();
        for (ItemDeuda item : items) {
            if (item.getEstado() == EstadoItem.PENDIENTE) {
                pendiente = pendiente.add(item.getImporte());
            } else if (item.getEstado() == EstadoItem.PAGADO) {
                pagado = pagado.add(item.getImporte());
            }
        }
        List<ItemDeudaResponse> respuesta = items.stream()
                .map(item -> deudaMapper.toItemResponse(item, pagoPorItem.get(item.getId())))
                .toList();
        return EstadoCuentaResponse.builder()
                .titular(titular)
                .items(respuesta)
                .totalPendiente(pendiente)
                .totalPagado(pagado)
                .build();
    }
}
