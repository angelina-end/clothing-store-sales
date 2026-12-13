package com.store.dto;

import com.store.model.Category;

/**
 * Фильтр для поиска товаров (SQL WHERE).
 */
public record ProductFilter(
        String namePart,
        Long brandId,
        Category category,
        String color,
        String sizeValue,
        Boolean onlyInStock,
        Boolean onlyActive,
        String orderBy,   // whitelist: name, price, stock_quantity, brand_name
        boolean ascending,
        int limit,
        int offset
) {
    public ProductFilter {
        if (limit <= 0) limit = 50;
        if (offset < 0) offset = 0;
        if (orderBy == null || orderBy.isBlank()) orderBy = "name";
    }
}
