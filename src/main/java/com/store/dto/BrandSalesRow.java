package com.store.dto;

import java.math.BigDecimal;

/** Строка аналитического отчёта. */
public record BrandSalesRow(String brandName, long quantity, BigDecimal revenue) {
}
