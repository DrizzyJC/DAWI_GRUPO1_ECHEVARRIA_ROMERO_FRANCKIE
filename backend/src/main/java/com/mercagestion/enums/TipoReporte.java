package com.mercagestion.enums;

import com.mercagestion.exception.SolicitudInvalidaException;

public enum TipoReporte {
    CAJA_DIARIO("caja-diario"),
    DEUDAS_POR_SOCIO("deudas-por-socio");

    private final String ruta;

    TipoReporte(String ruta) {
        this.ruta = ruta;
    }

    public String getRuta() {
        return ruta;
    }

    public static TipoReporte desdeRuta(String valor) {
        for (TipoReporte tipo : values()) {
            if (tipo.ruta.equalsIgnoreCase(valor)) {
                return tipo;
            }
        }
        throw new SolicitudInvalidaException("El reporte debe ser caja-diario o deudas-por-socio.");
    }
}
