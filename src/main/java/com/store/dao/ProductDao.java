package com.store.dao;

import com.store.dto.ProductFilter;
import com.store.model.Product;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ProductDao {
    List<Product> findByFilter(ProductFilter filter);

    Optional<Product> findById(Long id);

    /**
     * Загрузка с блокировкой строки (SELECT ... FOR UPDATE) внутри транзакции.
     */
    Optional<Product> findByIdForUpdate(Connection conn, Long id);

    Product save(Product product);

    void update(Product product);

    /** Мягкое удаление: товар остаётся в истории продаж. */
    void deactivate(Long id);

    void updateStock(Connection conn, Long productId, int newQuantity);
}
