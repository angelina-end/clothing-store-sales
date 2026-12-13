package com.store.dto;

import java.util.List;

/** Запрос на создание продажи. */
public record SaleCreateRequest(String note, List<SaleItemRequest> items) {
    public record SaleItemRequest(Long productId, int quantity) {
    }
}
