package com.mercagestion.exception;

import com.mercagestion.dto.ErrorFila;
import java.util.List;

public class CargaInvalidaException extends RuntimeException {

    private final transient List<ErrorFila> errores;

    public CargaInvalidaException(String mensaje, List<ErrorFila> errores) {
        super(mensaje);
        this.errores = List.copyOf(errores);
    }

    public List<ErrorFila> getErrores() {
        return errores;
    }
}
