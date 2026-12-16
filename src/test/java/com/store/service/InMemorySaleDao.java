package com.store.service;

import com.store.dao.SaleDao;
import com.store.dto.BrandSalesRow;
import com.store.dto.SalesByDayRow;
import com.store.dto.TopProductRow;
import com.store.model.Sale;
import com.store.model.SaleItem;
import com.store.model.SaleStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
//тестовая заглушка SaleDao, хранящая продажи и позиции в памяти и реализующая вставку, поиск,
// фильтр по дате/статусу и обновление статуса/суммы, а аналитические методы возвращают пустые списки.
public class InMemorySaleDao implements SaleDao {

    private final Map<Long, Sale> store = new LinkedHashMap<>();
    private final AtomicLong saleSeq = new AtomicLong(1);
    private final AtomicLong itemSeq = new AtomicLong(1);

    @Override
    public Sale insertSale(Connection conn, Sale sale) {
        long id = saleSeq.getAndIncrement();
        sale.setId(id);
        store.put(id, sale);
        return sale;
    }

    @Override
    public void insertSaleItem(Connection conn, SaleItem item) {
        item.setId(itemSeq.getAndIncrement());
        Sale sale = store.get(item.getSaleId());
        if (sale != null) {
            sale.addItem(item);
        }
    }

    @Override
    public Optional<Sale> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Sale> findByDateRange(LocalDate from, LocalDate to, SaleStatus status) {
        return store.values().stream()
                .filter(s -> !s.getSaleDate().isBefore(from) && !s.getSaleDate().isAfter(to))
                .filter(s -> status == null || s.getStatus() == status)
                .collect(Collectors.toList());
    }

    @Override
    public void updateStatus(Connection conn, Long saleId, SaleStatus status) {
        Sale s = store.get(saleId);
        if (s != null) s.setStatus(status);
    }

    @Override
    public void updateTotal(Connection conn, Long saleId, BigDecimal total) {
        Sale s = store.get(saleId);
        if (s != null) s.setTotalAmount(total);
    }

    @Override
    public Optional<Sale> findByIdForUpdate(Connection conn, Long id) {
        return findById(id);
    }

    @Override
    public List<SalesByDayRow> salesByDay(LocalDate from, LocalDate to) {
        return List.of();
    }

    @Override
    public List<TopProductRow> topProducts(LocalDate from, LocalDate to, int limit) {
        return List.of();
    }

    @Override
    public List<BrandSalesRow> salesByBrand(LocalDate from, LocalDate to) {
        return List.of();
    }
}
