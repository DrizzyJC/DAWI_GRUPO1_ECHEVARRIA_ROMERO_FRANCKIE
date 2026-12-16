package com.mercagestion.util;

import java.text.Normalizer;
import java.util.Locale;

public final class Texto {

    private Texto() {
    }

    public static String vacioANulo(String valor) {
        if (valor == null) {
            return null;
        }
        String recortado = valor.trim();
        return recortado.isEmpty() ? null : recortado;
    }

    public static String normalizar(String valor) {
        if (valor == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(valor, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.trim().toLowerCase(Locale.ROOT);
    }

    public static String patronBusqueda(String valor) {
        String limpio = valor == null ? "" : valor.trim().toLowerCase(Locale.ROOT).replace("%", "").replace("_", "");
        return "%" + limpio + "%";
    }
}
