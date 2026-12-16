package com.store.model;

/**
 * Категория товара: одежда или обувь.
 */
public enum Category {//enum (перечисление) — это особый тип, который имеет строго фиксированный набор значений
    CLOTHES,
    SHOES;

    public static Category fromString(String value) {// строка бд=объект категории
        if (value == null) {
            throw new IllegalArgumentException("Category value cannot be null");
        }
        return Category.valueOf(value.trim().toUpperCase());
    }

    public String getDisplayName() {
        return switch (this) {
            case CLOTHES -> "Одежда";
            case SHOES -> "Обувь";
        };
    }
}
