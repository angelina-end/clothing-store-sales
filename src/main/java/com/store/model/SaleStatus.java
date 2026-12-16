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
    public Set<SaleStatus> allowedTransitions() {//метод возвращает множество объектов
        return switch (this) {
            case NEW -> EnumSet.of(COMPLETED, CANCELLED);
            case COMPLETED -> EnumSet.of(CANCELLED); // возврат / отмена завершённой продажи
            case CANCELLED -> EnumSet.noneOf(SaleStatus.class); // финальный, создаёт пустое множество для типа SaleStatus
        };
    }


    public boolean canTransitionTo(SaleStatus target) {
        return allowedTransitions().contains(target);
    }
// для строки выше проверяет можно ли перейти в другой статус и выводит тру или фолс (из нью-комплитед)
    public String getDisplayName() {
        return switch (this) {
            case NEW -> "Новая";
            case COMPLETED -> "Завершена";
            case CANCELLED -> "Отменена";
        };
    }
}
