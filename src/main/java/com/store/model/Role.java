package com.store.model;

/**
 * Роли пользователей системы.
 */
public enum Role {
    ADMIN,
    CASHIER;

    public static Role fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Role value cannot be null");
        }
        return Role.valueOf(value.trim().toUpperCase());//valueOf — метод enum. Он принимает строку с именем константы и возвращает соответствующий объект
    }
}
