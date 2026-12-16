package com.store.service;

import com.store.dao.BrandDao;
import com.store.dao.UserDao;
import com.store.dto.ProductFilter;
import com.store.exception.BusinessException;
import com.store.exception.ValidationException;
import com.store.model.*;
import com.store.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ProductServiceTest {
//тесты проверяют ProductServiceImpl с заглушками DAO: поиск по фильтру, создание \
// (успех/ошибки валидации/нет прав), получение по id, обновление, мягкое удаление. @BeforeEach готовит
// окружение перед каждым тестом.
    private InMemoryProductDao productDao;
    private ProductService productService;
    private AuthService authService;
    private User admin;

    @BeforeEach
    void setUp() {
        productDao = new InMemoryProductDao();

        BrandDao brandDao = new BrandDao() {
            @Override
            public List<Brand> findAll() {
                return List.of(new Brand(1L, "Nike", "USA", LocalDateTime.now()));
            }
            @Override
            public Optional<Brand> findById(Long id) {
                return id == 1L ? Optional.of(new Brand(1L, "Nike", "USA", LocalDateTime.now())) : Optional.empty();
            }
        };

        UserDao userDao = new UserDao() {
            @Override
            public Optional<User> findByUsername(String username) {
                return "admin".equals(username) ? Optional.of(admin) : Optional.empty();
            }
        };

        String salt = PasswordUtil.generateSalt();
        admin = new User(1L, "admin", PasswordUtil.hashPassword("admin123", salt),
                salt, Role.ADMIN, "Admin", true, LocalDateTime.now());

        authService = new AuthServiceImpl(userDao);
        authService.login("admin", "admin123");
        productService = new ProductServiceImpl(productDao, brandDao, authService);

        Product p = new Product(null, "Test Shoe", 1L, "Nike", Category.SHOES,
                "Белый", "42", new BigDecimal("5000"), 10, null, true, LocalDateTime.now());
        productDao.save(p);
    }

    @Test
    void search_byName() {
        ProductFilter f = new ProductFilter("Shoe", null, null, null, null, null, true, "name", true, 50, 0);
        List<Product> list = productService.search(f);
        assertEquals(1, list.size());
    }

    @Test
    void search_bySize() {
        ProductFilter f = new ProductFilter(null, null, null, null, "42", null, true, "name", true, 50, 0);
        assertEquals(1, productService.search(f).size());
    }

    @Test
    void create_success() {
        Product p = new Product();
        p.setName("New Item");
        p.setBrandId(1L);
        p.setCategory(Category.CLOTHES);
        p.setColor("Синий");
        p.setSizeValue("M");
        p.setPrice(new BigDecimal("1500"));
        p.setStockQuantity(5);
        p.setActive(true);
        Product saved = productService.create(p);
        assertNotNull(saved.getId());
    }

    @Test
    void create_emptyName_throws() {
        Product p = new Product();
        p.setName("  ");
        p.setBrandId(1L);
        p.setCategory(Category.CLOTHES);
        p.setColor("Синий");
        p.setSizeValue("M");
        p.setPrice(new BigDecimal("1500"));
        p.setStockQuantity(5);
        assertThrows(ValidationException.class, () -> productService.create(p));
    }

    @Test
    void create_negativePrice_throws() {
        Product p = new Product();
        p.setName("Bad");
        p.setBrandId(1L);
        p.setCategory(Category.CLOTHES);
        p.setColor("Синий");
        p.setSizeValue("M");
        p.setPrice(new BigDecimal("-10"));
        p.setStockQuantity(5);
        assertThrows(ValidationException.class, () -> productService.create(p));
    }

    @Test
    void create_withoutAuth_throws() {
        authService.logout();
        Product p = new Product();
        p.setName("X");
        p.setBrandId(1L);
        p.setCategory(Category.CLOTHES);
        p.setColor("Синий");
        p.setSizeValue("M");
        p.setPrice(new BigDecimal("100"));
        p.setStockQuantity(1);
        assertThrows(BusinessException.class, () -> productService.create(p));
    }

    @Test
    void getById_notFound() {
        assertThrows(Exception.class, () -> productService.getById(999L));
    }

    @Test
    void update_changesPrice() {
        Product p = productService.getById(1L);
        p.setPrice(new BigDecimal("6000.50"));
        productService.update(p);
        assertEquals(new BigDecimal("6000.50"), productService.getById(1L).getPrice());
    }

    @Test
    void delete_hidesProductFromSearch() {
        productService.delete(1L);
        ProductFilter f = new ProductFilter(null, null, null, null, null, null, true, "name", true, 50, 0);
        assertTrue(productService.search(f).isEmpty());
    }

    @Test
    void create_badSize_throws() {
        Product p = productService.getById(1L);
        p.setSizeValue("abc");
        assertThrows(ValidationException.class, () -> productService.update(p));
    }
}
