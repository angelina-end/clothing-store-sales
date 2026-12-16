package com.store.service;

import com.store.dao.TransactionManager;

import java.sql.Connection;
import java.util.function.Function;

/** Заглушка: выполняет действие без соединения с БД.
 *  Используется в SaleServiceTest, чтобы тестировать SaleServiceImpl без БД. */
public class InMemoryTransactionManager implements TransactionManager {
    @Override
    public <T> T inTransaction(Function<Connection, T> action) {
        return action.apply(null);
    }
}
