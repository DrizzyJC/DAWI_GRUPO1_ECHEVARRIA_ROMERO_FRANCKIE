package com.mercagestion.service;

import com.mercagestion.dto.PagoRequest;
import com.mercagestion.dto.PagoResponse;

public interface PagoService {

    PagoResponse registrarPago(PagoRequest request);
}
