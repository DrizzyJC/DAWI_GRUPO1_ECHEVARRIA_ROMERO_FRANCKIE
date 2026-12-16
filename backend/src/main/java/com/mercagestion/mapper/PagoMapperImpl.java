package com.mercagestion.mapper;

import com.mercagestion.dto.PagoDetalleResponse;
import com.mercagestion.dto.PagoResponse;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.Pago;
import com.mercagestion.entity.PagoItem;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PagoMapperImpl implements PagoMapper {

    private final TitularMapper titularMapper;

    @Override
    public PagoResponse toResponse(Pago pago) {
        List<PagoDetalleResponse> detalle = pago.getItems().stream().map(this::toDetalle).toList();
        return PagoResponse.builder()
                .id(pago.getId())
                .fechaHora(pago.getFechaHora())
                .total(pago.getTotal())
                .medioPago(pago.getMedioPago())
                .nroOperacion(pago.getNroOperacion())
                .titular(titularMapper.desdeSocio(pago.getSocio()))
                .usuario(pago.getUsuario().getNombreCompleto())
                .detalle(detalle)
                .build();
    }

    private PagoDetalleResponse toDetalle(PagoItem pagoItem) {
        ItemDeuda item = pagoItem.getItemDeuda();
        return PagoDetalleResponse.builder()
                .itemId(item.getId())
                .puestoCodigo(item.getDeuda().getPuesto().getCodigo())
                .motivo(item.getMotivoCobro().getNombre())
                .descripcion(item.getDescripcion())
                .importePagado(pagoItem.getImportePagado())
                .build();
    }
}
