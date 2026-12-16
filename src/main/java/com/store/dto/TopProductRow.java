package com.store.dto;

import java.math.BigDecimal;

/** Строка аналитического отчёта. */
public record TopProductRow(String productName, String brandName, long quantity, BigDecimal revenue) {
}

/** record — это короткая запись для «неизменяемого контейнера данных».(final)
 здесь не нужно вручную писать поля, конструктор,
 геттеры, equals/hashCode/toString **/