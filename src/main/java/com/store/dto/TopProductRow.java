package com.store.dto;

import java.math.BigDecimal;

/** Строка аналитического отчёта. */
public record TopProductRow(String productName, String brandName, long quantity, BigDecimal revenue) {
}
