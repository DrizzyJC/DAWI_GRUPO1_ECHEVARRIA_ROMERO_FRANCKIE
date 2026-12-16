package com.mercagestion.enums;

import com.mercagestion.exception.SolicitudInvalidaException;

public enum FormatoExportacion {
    PDF("pdf"),
    EXCEL("excel");

    private final String texto;

    FormatoExportacion(String texto) {
        this.texto = texto;
    }

    public static FormatoExportacion desdeTexto(String valor) {
        for (FormatoExportacion formato : values()) {
            if (formato.texto.equalsIgnoreCase(valor)) {
                return formato;
            }
        }
        throw new SolicitudInvalidaException("El formato debe ser pdf o excel.");
    }
}
