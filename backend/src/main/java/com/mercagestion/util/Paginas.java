package com.mercagestion.util;

import com.mercagestion.dto.PageResponse;
import java.util.List;
import org.springframework.data.domain.Page;

public final class Paginas {

    public static final int TAMANO_MAXIMO = 1000;
    public static final int TAMANO_POR_DEFECTO = 10;

    private Paginas() {
    }

    public static int numero(int page) {
        return Math.max(page, 0);
    }

    public static int tamano(int size) {
        if (size <= 0) {
            return TAMANO_POR_DEFECTO;
        }
        return Math.min(size, TAMANO_MAXIMO);
    }

    public static <T> PageResponse<T> de(Page<?> pagina, List<T> contenido) {
        return PageResponse.<T>builder()
                .content(contenido)
                .totalElements(pagina.getTotalElements())
                .totalPages(pagina.getTotalPages())
                .number(pagina.getNumber())
                .size(pagina.getSize())
                .build();
    }
}
