package com.mercagestion.mapper;

import com.mercagestion.dto.ItemDeudaResponse;
import com.mercagestion.entity.Deuda;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.Puesto;

public interface DeudaMapper {

    ItemDeudaResponse toItemResponse(ItemDeuda item, Long pagoId);
}
