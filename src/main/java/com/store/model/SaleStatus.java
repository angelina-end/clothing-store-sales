package com.store.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Статусная модель продажи с проверкой допустимых переходов.
 */
public enum SaleStatus {
    NEW,
    COMPLETED,
    CANCELLED;

    public static SaleStatus fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("SaleStatus value cannot be null");
        }
        return SaleStatus.valueOf(value.trim().toUpperCase());
    }

    /**
     * Возвращает множество статусов, в которые разрешён переход из текущего.
     */
    public Set<SaleStatus> allowedTransitions() {
        return switch (this) {
            case NEW -> EnumSet.of(COMPLETED, CANCELLED);
            case COMPLETED -> EnumSet.of(CANCELLED); // возврат / отмена завершённой продажи
            case CANCELLED -> EnumSet.noneOf(SaleStatus.class); // финальный
        };
    }

    /**
     * Проверяет, разрешён ли переход в указанный статус.
     */
    public boolean canTransitionTo(SaleStatus target) {
        return allowedTransitions().contains(target);
    }

    public String getDisplayName() {
        return switch (this) {
            case NEW -> "Новая";
            case COMPLETED -> "Завершена";
            case CANCELLED -> "Отменена";
        };
    }
}
