package com.store.dto;

import java.math.BigDecimal;

/** Строка аналитического отчёта. */
public record SalesByDayRow(java.time.LocalDate day, long salesCount, BigDecimal total) {
}
