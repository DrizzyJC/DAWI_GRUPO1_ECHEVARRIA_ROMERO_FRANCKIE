package com.mercagestion.dto;

import lombok.Builder;
import java.util.List;

@Builder
public record PageResponse<T>(List<T> content, long totalElements, int totalPages, int number, int size) {
}
