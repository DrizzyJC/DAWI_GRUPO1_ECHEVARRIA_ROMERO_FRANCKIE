package com.mercagestion.service;

import com.mercagestion.dto.DeudaRequest;
import com.mercagestion.dto.DeudaResponse;
import com.mercagestion.dto.EstadoCuentaResponse;
import com.mercagestion.dto.ItemDeudaResponse;

public interface DeudaService {

    DeudaResponse crear(DeudaRequest request);

    ItemDeudaResponse anularItem(Long itemId);

    EstadoCuentaResponse estadoCuentaSocio(Long socioId);

    EstadoCuentaResponse estadoCuentaAsociacion();
}
