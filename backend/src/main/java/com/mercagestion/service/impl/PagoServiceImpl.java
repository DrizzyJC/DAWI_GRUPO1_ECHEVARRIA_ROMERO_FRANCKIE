package com.mercagestion.service.impl;

import com.mercagestion.dto.PagoRequest;
import com.mercagestion.dto.PagoResponse;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.Pago;
import com.mercagestion.entity.PagoItem;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.EstadoItem;
import com.mercagestion.exception.RecursoNoEncontradoException;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.mapper.PagoMapper;
import com.mercagestion.repository.ItemDeudaRepository;
import com.mercagestion.repository.PagoRepository;
import com.mercagestion.security.UsuarioActual;
import com.mercagestion.service.PagoService;
import com.mercagestion.util.Dinero;
import com.mercagestion.util.Texto;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PagoServiceImpl implements PagoService {

    private final PagoRepository pagoRepository;
    private final ItemDeudaRepository itemDeudaRepository;
    private final UsuarioActual usuarioActual;
    private final PagoMapper pagoMapper;
    private final Clock clock;

    @Override
    @Transactional
    public PagoResponse registrarPago(PagoRequest request) {
        List<Long> ids = request.itemIds().stream().distinct().toList();
        List<ItemDeuda> items = ordenar(itemDeudaRepository.buscarConDetalle(ids), ids);
        items.forEach(this::validarPendiente);
        Socio socio = validarMismoTitular(items);
        BigDecimal total = items.stream()
                .map(ItemDeuda::getImporte)
                .reduce(Dinero.cero(), BigDecimal::add);

        Pago pago = Pago.builder()
                .fechaHora(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS))
                .total(total)
                .medioPago(request.medioPago())
                .nroOperacion(Texto.vacioANulo(request.nroOperacion()))
                .socio(socio)
                .usuario(usuarioActual.obtener())
                .build();
        items.forEach(item -> {
            pago.agregarItem(PagoItem.builder()
                    .itemDeuda(item)
                    .importePagado(item.getImporte())
                    .build());
            item.setEstado(EstadoItem.PAGADO);
        });
        return pagoMapper.toResponse(pagoRepository.save(pago));
    }

    private List<ItemDeuda> ordenar(List<ItemDeuda> encontrados, List<Long> ids) {
        Map<Long, ItemDeuda> porId = new HashMap<>();
        encontrados.forEach(item -> porId.put(item.getId(), item));
        return ids.stream()
                .map(id -> {
                    ItemDeuda item = porId.get(id);
                    if (item == null) {
                        throw new RecursoNoEncontradoException("El ítem " + id + " no existe.");
                    }
                    return item;
                })
                .toList();
    }

    private void validarPendiente(ItemDeuda item) {
        if (item.getEstado() != EstadoItem.PENDIENTE) {
            throw new ReglaNegocioException("El ítem «" + item.getMotivoCobro().getNombre() + "» del puesto "
                    + item.getDeuda().getPuesto().getCodigo() + " ya no está pendiente ("
                    + item.getEstado().name().toLowerCase(Locale.ROOT) + ") y no puede pagarse (RN-05).");
        }
    }

    private Socio validarMismoTitular(List<ItemDeuda> items) {
        Set<Long> titulares = new HashSet<>();
        for (ItemDeuda item : items) {
            Socio dueno = item.getDeuda().getPuesto().getSocio();
            titulares.add(dueno == null ? 0L : dueno.getId());
        }
        if (titulares.size() > 1) {
            throw new ReglaNegocioException(
                    "Los ítems de un mismo pago deben ser de un solo titular: un socio o la asociación (RN-06).");
        }
        return items.get(0).getDeuda().getPuesto().getSocio();
    }
}
