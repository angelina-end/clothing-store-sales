package com.store.service;

import com.store.dao.ProductDao;
import com.store.dao.SaleDao;
import com.store.dao.TransactionManager;
import com.store.dto.BrandSalesRow;
import com.store.dto.SalesByDayRow;
import com.store.dto.TopProductRow;
import com.store.dto.SaleCreateRequest;
import com.store.exception.BusinessException;
import com.store.exception.EntityNotFoundException;
import com.store.exception.ValidationException;
import com.store.model.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Сервис продаж с ручными JDBC-транзакциями и защитой от гонки остатков.
 */
public class SaleServiceImpl implements SaleService {

    private final SaleDao saleDao;
    private final ProductDao productDao;
    private final AuthService authService;

    /**
     * Защита от гонки внутри приложения; между процессами защищает SELECT ... FOR UPDATE.
     */
    private final ReentrantLock stockLock = new ReentrantLock();
    private final TransactionManager transactions;

    public SaleServiceImpl(SaleDao saleDao, ProductDao productDao, AuthService authService,
                           TransactionManager transactions) {
        this.saleDao = saleDao;
        this.productDao = productDao;
        this.authService = authService;
        this.transactions = transactions;
    }

    /**
     * Транзакция 1: продажа, позиции и списание остатков.
     */
    public Sale createSale(SaleCreateRequest request) {
        authService.requireRole(Role.ADMIN, Role.CASHIER);
        validateCreateRequest(request);

        stockLock.lock();
        try {
            return transactions.inTransaction(conn -> {
                Sale sale = new Sale();
                sale.setSaleDate(LocalDate.now());
                sale.setUserId(authService.getCurrentUser().getId());
                sale.setStatus(SaleStatus.NEW);
                sale.setNote(request.note());
                sale.setTotalAmount(BigDecimal.ZERO);
                saleDao.insertSale(conn, sale);

                //создаёт объект Sale (дата — сегодня, пользователь — текущий вошедший, статус NEW, примечание из
                // запроса, сумма 0) и вставляет его в таблицу sales. insertSale возвращает сгенерированный id

                BigDecimal total = BigDecimal.ZERO;
                List<SaleItem> items = new ArrayList<>();
                // единый порядок блокировок исключает взаимоблокировку двух продаж
                List<SaleCreateRequest.SaleItemRequest> ordered = request.items().stream()
                        .sorted(Comparator.comparing(SaleCreateRequest.SaleItemRequest::productId))
                        .toList();
                //  создаёт накопитель суммы total, список items для возврата, и сортирует позиции запроса
                //  по productId в ordered.
                for (SaleCreateRequest.SaleItemRequest line : ordered) {
                    Product product = lockProduct(conn, line.productId());
                    if (!product.isActive()) {
                        throw new BusinessException("Товар «" + product.getName() + "» снят с продажи");
                    }
                    if (product.getStockQuantity() < line.quantity()) {
                        throw new BusinessException("Недостаточно товара «" + product.getName() + "». В наличии: "
                                + product.getStockQuantity() + ", запрошено: " + line.quantity());
                    }
                    productDao.updateStock(conn, product.getId(), product.getStockQuantity() - line.quantity());
                    //Для каждой позиции из запроса: находит товар и блокирует его в БД, проверяет, что товар активен и его хватает на складе,
                    // уменьшает остаток, создаёт строку чека с данными товара и добавляет сумму к итогу.
                    SaleItem item = new SaleItem();
                    item.setSaleId(sale.getId());
                    item.setProductId(product.getId());
                    item.setProductName(product.getName());
                    item.setBrandName(product.getBrandName());
                    item.setSizeValue(product.getSizeValue());
                    item.setColor(product.getColor());
                    item.setQuantity(line.quantity());
                    item.setUnitPrice(product.getPrice());
                    saleDao.insertSaleItem(conn, item);
                    items.add(item);
                    total = total.add(product.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
                }
                //здаётся SaleItem — снимок данных товара на момент продажи, плюс saleId, productId, quantity.
                // Вставляется в sale_items, добавляется в список items, сумма total увеличивается на цена × количество.
                saleDao.updateTotal(conn, sale.getId(), total);
                saleDao.updateStatus(conn, sale.getId(), SaleStatus.COMPLETED);
                sale.setTotalAmount(total);
                sale.setStatus(SaleStatus.COMPLETED);
                sale.setItems(items);
                return sale;
            });//обновляет в БД итоговую сумму и статус (COMPLETED), заполняет эти же поля в объекте
            // Sale плюс список позиций и возвращает Sale из лямбды.
        } finally {
            stockLock.unlock();
        }
    }

    /**
     * Транзакция 2: отмена продажи и возврат товара на склад.
     */
    public void cancelSale(Long saleId) {
        authService.requireRole(Role.ADMIN, Role.CASHIER);

        stockLock.lock();
        try {
            transactions.inTransaction(conn -> {
                Sale sale = saleDao.findByIdForUpdate(conn, saleId)//загрузка продажи
                        .orElseThrow(() -> new EntityNotFoundException("Продажа не найдена: id=" + saleId));
                if (!sale.getStatus().canTransitionTo(SaleStatus.CANCELLED)) {
                    throw new BusinessException(
                            "Нельзя отменить продажу в статусе «" + sale.getStatus().getDisplayName() + "»");
                }
                for (SaleItem item : sale.getItems()) {// возрат на склад 3 строчка 1 перебор
                    Product product = lockProduct(conn, item.getProductId());// загружаем товар по productId с блокировкой строки
                    productDao.updateStock(conn, product.getId(), product.getStockQuantity() + item.getQuantity());
                }
                saleDao.updateStatus(conn, saleId, SaleStatus.CANCELLED);
                return null;
            });
        } finally {
            stockLock.unlock();
        }
    }

    private Product lockProduct(Connection conn, Long id) {
        return productDao.findByIdForUpdate(conn, id)
                .orElseThrow(() -> new EntityNotFoundException("Товар не найден: id=" + id));
    }

    public Sale getById(Long id) {
        return saleDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Продажа не найдена: id=" + id));
    }

    public List<Sale> findByDateRange(LocalDate from, LocalDate to, SaleStatus status) {
        validatePeriod(from, to);
        return saleDao.findByDateRange(from, to, status);
    }

    public List<SalesByDayRow> reportSalesByDay(LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        return saleDao.salesByDay(from, to);
    }

    public List<TopProductRow> reportTopProducts(LocalDate from, LocalDate to, int limit) {
        validatePeriod(from, to);
        return saleDao.topProducts(from, to, limit);
    }

    public List<BrandSalesRow> reportSalesByBrand(LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        return saleDao.salesByBrand(from, to);
    }

    private void validatePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new ValidationException("Даты периода обязательны");
        }
        if (from.isAfter(to)) {
            throw new ValidationException("Дата начала не может быть позже даты окончания");
        }
    }

    private void validateCreateRequest(SaleCreateRequest request) {
        if (request == null) {
            throw new ValidationException("Данные продажи обязательны");
        }
        if (request.note() != null && request.note().length() > 300) {
            throw new ValidationException("Примечание не должно превышать 300 символов");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new ValidationException("Список товаров в продаже не может быть пустым");
        }

        Set<Long> productIds = new HashSet<>();
        for (SaleCreateRequest.SaleItemRequest item : request.items()) {
            if (item == null) {
                throw new ValidationException("Позиция продажи не может быть пустой");
            }
            if (item.productId() == null || item.productId() <= 0) {
                throw new ValidationException("Id товара должен быть положительным числом");
            }
            if (!productIds.add(item.productId())) {
                throw new ValidationException("Один товар не должен повторяться в нескольких позициях продажи");
            }
            if (item.quantity() <= 0) {
                throw new ValidationException("Количество должно быть положительным");
            }
            if (item.quantity() > 1000) {
                throw new ValidationException("Слишком большое количество в одной позиции");
            }
        }
    }
}
//проверяем, что каждая позиция не null, productId положительный и уникальный среди позиций,
// quantity в диапазоне 1..1000. При нарушении — ValidationException с понятным текстом.