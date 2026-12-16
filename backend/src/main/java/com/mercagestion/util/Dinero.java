package com.mercagestion.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Dinero {

    private Dinero() {
    }

    public static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal cero() {
        return BigDecimal.ZERO.setScale(2);
    }
}
