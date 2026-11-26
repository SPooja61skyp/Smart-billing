package com.smartbilling.dto;

import java.util.List;

public record StockLogPageResponse(
        List<StockLogResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}