package com.mercagestion.mapper;

import com.mercagestion.dto.ItemDeudaResponse;
import com.mercagestion.entity.Deuda;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.Puesto;
import org.springframework.stereotype.Component;

@Component
public class DeudaMapperImpl implements DeudaMapper {

    @Override
    public ItemDeudaResponse toItemResponse(ItemDeuda item, Long pagoId) {
        Deuda deuda = item.getDeuda();
        Puesto puesto = deuda.getPuesto();
        return ItemDeudaResponse.builder()
                .id(item.getId())
                .deudaId(deuda.getId())
                .puestoId(puesto.getId())
                .puestoCodigo(puesto.getCodigo())
                .motivoCobroId(item.getMotivoCobro().getId())
                .motivo(item.getMotivoCobro().getNombre())
                .descripcion(item.getDescripcion())
                .importe(item.getImporte())
                .estado(item.getEstado())
                .fechaEmision(deuda.getFechaEmision())
                .pagoId(pagoId)
                .build();
    }
}
