package com.store.service;

import com.store.dto.BrandSalesRow;
import com.store.dto.SaleCreateRequest;
import com.store.dto.SalesByDayRow;
import com.store.dto.TopProductRow;
import com.store.model.Sale;
import com.store.model.SaleStatus;
import java.time.LocalDate;
import java.util.List;

public interface SaleService {
    Sale createSale(SaleCreateRequest request);

    void cancelSale(Long saleId);

    Sale getById(Long id);

    List<Sale> findByDateRange(LocalDate from, LocalDate to, SaleStatus status);

    List<SalesByDayRow> reportSalesByDay(LocalDate from, LocalDate to);

    List<TopProductRow> reportTopProducts(LocalDate from, LocalDate to, int limit);

    List<BrandSalesRow> reportSalesByBrand(LocalDate from, LocalDate to);
}
