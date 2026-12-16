package com.store.service;

import com.store.dao.UserDao;
import com.store.dto.SaleCreateRequest;
import com.store.exception.BusinessException;
import com.store.exception.EntityNotFoundException;
import com.store.exception.ValidationException;
import com.store.model.*;
import com.store.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 *  тесты проверяют SaleServiceImpl с заглушками DAO: создание продажи (успех, несколько позиций,
 *  нехватка товара, не найден товар, валидация), отмену (возврат остатков, повторная отмена, не найдена),
 *  чтение по id и периоду, гонку за последний товар, переходы статусов.
 */
class SaleServiceTest {

    private InMemoryProductDao productDao;
    private InMemorySaleDao saleDao;
    private AuthService authService;
    private SaleService saleService;
    private User cashier;

    @BeforeEach
    void setUp() {
        productDao = new InMemoryProductDao();
        saleDao = new InMemorySaleDao();

        UserDao userDao = new UserDao() {
            @Override
            public Optional<User> findByUsername(String username) {
                if ("cashier".equals(username)) return Optional.of(cashier);
                return Optional.empty();
            }
        };

        String salt = PasswordUtil.generateSalt();
        cashier = new User(1L, "cashier", PasswordUtil.hashPassword("cashier123", salt),
                salt, Role.CASHIER, "Кассир Тест", true, LocalDateTime.now());

        authService = new AuthServiceImpl(userDao);
        authService.login("cashier", "cashier123");

        saleService = new SaleServiceImpl(saleDao, productDao, authService, new InMemoryTransactionManager());

        // seed products
        Product p1 = new Product(null, "Air Max", 1L, "Nike", Category.SHOES,
                "Белый", "42", new BigDecimal("10000.00"), 5, null, true, LocalDateTime.now());
        productDao.save(p1);
        Product p2 = new Product(null, "Футболка", 2L, "H&M", Category.CLOTHES,
                "Чёрный", "M", new BigDecimal("999.00"), 20, null, true, LocalDateTime.now());
        productDao.save(p2);
        Product p3 = new Product(null, "Редкие ботинки", 1L, "Nike", Category.SHOES,
                "Коричневый", "43", new BigDecimal("20000.00"), 1, null, true, LocalDateTime.now());
        productDao.save(p3);
    }

    @Test
    void createSale_success_decreasesStock() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(1L, 2)));
        Sale sale = saleService.createSale(req);

        assertNotNull(sale.getId());
        assertEquals(SaleStatus.COMPLETED, sale.getStatus());
        assertEquals(0, new BigDecimal("20000.00").compareTo(sale.getTotalAmount()));
        assertEquals(3, productDao.findById(1L).orElseThrow().getStockQuantity());
    }

    @Test
    void createSale_multipleItems() {
        SaleCreateRequest req = new SaleCreateRequest("тест",
                List.of(
                        new SaleCreateRequest.SaleItemRequest(1L, 1),
                        new SaleCreateRequest.SaleItemRequest(2L, 3)
                ));
        Sale sale = saleService.createSale(req);
        assertEquals(0, new BigDecimal("12997.00").compareTo(sale.getTotalAmount()));
        assertEquals(2, sale.getItems().size());
        assertEquals(4, productDao.findById(1L).orElseThrow().getStockQuantity());
        assertEquals(17, productDao.findById(2L).orElseThrow().getStockQuantity());
    }

    @Test
    void createSale_insufficientStock_throwsBusinessException() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(1L, 10)));
        assertThrows(BusinessException.class, () -> saleService.createSale(req));
        // stock unchanged
        assertEquals(5, productDao.findById(1L).orElseThrow().getStockQuantity());
    }

    @Test
    void createSale_productNotFound_throws() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(999L, 1)));
        assertThrows(EntityNotFoundException.class, () -> saleService.createSale(req));
    }

    @Test
    void createSale_emptyItems_throwsValidation() {
        SaleCreateRequest req = new SaleCreateRequest(null, List.of());
        assertThrows(ValidationException.class, () -> saleService.createSale(req));
    }

    @Test
    void createSale_zeroQuantity_throwsValidation() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(1L, 0)));
        assertThrows(ValidationException.class, () -> saleService.createSale(req));
    }

    @Test
    void createSale_negativeQuantity_throwsValidation() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(1L, -1)));
        assertThrows(ValidationException.class, () -> saleService.createSale(req));
    }

    @Test
    void cancelSale_restoresStock() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(3L, 1)));
        Sale sale = saleService.createSale(req);
        assertEquals(0, productDao.findById(3L).orElseThrow().getStockQuantity());

        saleService.cancelSale(sale.getId());
        assertEquals(1, productDao.findById(3L).orElseThrow().getStockQuantity());
        assertEquals(SaleStatus.CANCELLED, saleService.getById(sale.getId()).getStatus());
    }

    @Test
    void cancelSale_alreadyCancelled_throws() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(2L, 1)));
        Sale sale = saleService.createSale(req);
        saleService.cancelSale(sale.getId());
        assertThrows(BusinessException.class, () -> saleService.cancelSale(sale.getId()));
    }

    @Test
    void cancelSale_notFound_throws() {
        assertThrows(EntityNotFoundException.class, () -> saleService.cancelSale(999L));
    }

    @Test
    void getById_success() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(2L, 1)));
        Sale created = saleService.createSale(req);
        Sale found = saleService.getById(created.getId());
        assertEquals(created.getId(), found.getId());
        assertEquals(SaleStatus.COMPLETED, found.getStatus());
    }

    @Test
    void findByDateRange_validation() {
        assertThrows(ValidationException.class,
                () -> saleService.findByDateRange(null, LocalDate.now(), null));
        assertThrows(ValidationException.class,
                () -> saleService.findByDateRange(LocalDate.now(), LocalDate.now().minusDays(1), null));
    }

    @Test
    void findByDateRange_returnsCreated() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(2L, 1)));
        saleService.createSale(req);
        List<Sale> list = saleService.findByDateRange(LocalDate.now().minusDays(1), LocalDate.now(), null);
        assertFalse(list.isEmpty());
    }

    @Test
    void lastItemRace_onlyOneSucceeds() throws Exception {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(3L, 1)));
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        Callable<Boolean> buy = () -> {
            start.await();
            try {
                saleService.createSale(req);
                return true;
            } catch (BusinessException e) {
                return false;
            }
        };
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            results.add(pool.submit(buy));
        }
        start.countDown();
        int sold = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) sold++;
        }
        pool.shutdown();
        assertEquals(1, sold);
        assertEquals(0, productDao.findById(3L).orElseThrow().getStockQuantity());
    }

    @Test
    void saleStatusTransitions() {
        assertTrue(SaleStatus.NEW.canTransitionTo(SaleStatus.COMPLETED));
        assertTrue(SaleStatus.NEW.canTransitionTo(SaleStatus.CANCELLED));
        assertTrue(SaleStatus.COMPLETED.canTransitionTo(SaleStatus.CANCELLED));
        assertFalse(SaleStatus.CANCELLED.canTransitionTo(SaleStatus.COMPLETED));
    }
    @Test
    void createSale_noteLongerThan300Characters_throwsValidation() {
        SaleCreateRequest req = new SaleCreateRequest("x".repeat(301),
                List.of(new SaleCreateRequest.SaleItemRequest(1L, 1)));
        assertThrows(ValidationException.class, () -> saleService.createSale(req));
    }

    @Test
    void createSale_duplicateProductIds_throwsValidation() {
        SaleCreateRequest req = new SaleCreateRequest(null, List.of(
                new SaleCreateRequest.SaleItemRequest(1L, 1),
                new SaleCreateRequest.SaleItemRequest(1L, 2)));
        assertThrows(ValidationException.class, () -> saleService.createSale(req));
    }

    @Test
    void createSale_nonPositiveProductId_throwsValidation() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                List.of(new SaleCreateRequest.SaleItemRequest(0L, 1)));
        assertThrows(ValidationException.class, () -> saleService.createSale(req));
    }

    @Test
    void createSale_nullLine_throwsValidation() {
        SaleCreateRequest req = new SaleCreateRequest(null,
                java.util.Arrays.asList((SaleCreateRequest.SaleItemRequest) null));
        assertThrows(ValidationException.class, () -> saleService.createSale(req));
    }

}
