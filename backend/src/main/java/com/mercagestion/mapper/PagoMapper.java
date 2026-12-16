package com.mercagestion.mapper;

import com.mercagestion.dto.PagoDetalleResponse;
import com.mercagestion.dto.PagoResponse;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.Pago;
import com.mercagestion.entity.PagoItem;
import java.util.List;

public interface PagoMapper {

    PagoResponse toResponse(Pago pago);
}
