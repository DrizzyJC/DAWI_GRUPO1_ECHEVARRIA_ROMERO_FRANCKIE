package com.mercagestion.dto;

import java.util.List;

public record ErrorCargaResponse(String mensaje, List<ErrorFila> errores) {
}
