package com.store.dao;

import com.store.dto.BrandSalesRow;
import com.store.dto.SalesByDayRow;
import com.store.dto.TopProductRow;
import com.store.model.Sale;
import com.store.model.SaleItem;
import com.store.model.SaleStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SaleDao {
    Sale insertSale(Connection conn, Sale sale);

    void insertSaleItem(Connection conn, SaleItem item);

    Optional<Sale> findById(Long id);

    /** Продажа с позициями; строка продажи блокируется до конца транзакции. */
    Optional<Sale> findByIdForUpdate(Connection conn, Long id);

    List<Sale> findByDateRange(LocalDate from, LocalDate to, SaleStatus status);

    void updateStatus(Connection conn, Long saleId, SaleStatus status);

    void updateTotal(Connection conn, Long saleId, BigDecimal total);

    List<SalesByDayRow> salesByDay(LocalDate from, LocalDate to);

    List<TopProductRow> topProducts(LocalDate from, LocalDate to, int limit);

    List<BrandSalesRow> salesByBrand(LocalDate from, LocalDate to);
}
