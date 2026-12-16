package com.store.service;

import com.store.dao.ProductDao;
import com.store.dto.ProductFilter;
import com.store.model.Product;

import java.sql.Connection;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 *  тестовая заглушка ProductDao, которая хранит товары в памяти (Map), а не в БД: ищет по фильтру
 *  (потоковая фильтрация полей), находит по id, сохраняет с генерацией id, обновляет, деактивирует и
 *  меняет остаток. Используется в тестах сервисов вместо JdbcProductDao.
 */
public class InMemoryProductDao implements ProductDao {

    private final Map<Long, Product> store = new LinkedHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    @Override
    public List<Product> findByFilter(ProductFilter filter) {
        return store.values().stream()
                .filter(p -> filter.onlyActive() == null || !filter.onlyActive() || p.isActive())
                .filter(p -> filter.brandId() == null || Objects.equals(p.getBrandId(), filter.brandId()))
                .filter(p -> filter.category() == null || p.getCategory() == filter.category())
                .filter(p -> filter.color() == null || p.getColor().toLowerCase().contains(filter.color().toLowerCase()))
                .filter(p -> filter.sizeValue() == null || p.getSizeValue().equals(filter.sizeValue()))
                .filter(p -> filter.namePart() == null || p.getName().toLowerCase().contains(filter.namePart().toLowerCase()))
                .filter(p -> !Boolean.TRUE.equals(filter.onlyInStock()) || p.getStockQuantity() > 0)
                .limit(filter.limit())
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Product> findByIdForUpdate(Connection conn, Long id) {
        return findById(id);
    }

    @Override
    public Product save(Product product) {
        long id = seq.getAndIncrement();
        product.setId(id);
        store.put(id, product);
        return product;
    }

    @Override
    public void update(Product product) {
        store.put(product.getId(), product);
    }

    @Override
    public void deactivate(Long id) {
        store.get(id).setActive(false);
    }

    @Override
    public void updateStock(Connection conn, Long productId, int newQuantity) {
        Product p = store.get(productId);
        if (p != null) {
            p.setStockQuantity(newQuantity);
        }
    }
}
