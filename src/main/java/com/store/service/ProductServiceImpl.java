package com.store.service;

import com.store.dao.BrandDao;
import com.store.dao.ProductDao;
import com.store.dto.ProductFilter;
import com.store.exception.EntityNotFoundException;
import com.store.exception.ValidationException;
import com.store.model.Brand;
import com.store.model.Category;
import com.store.model.Product;
import com.store.model.Role;

import java.math.BigDecimal;
import java.util.List;

public class ProductServiceImpl implements ProductService {

    private final ProductDao productDao;
    private final BrandDao brandDao;
    private final AuthService authService;

    public ProductServiceImpl(ProductDao productDao, BrandDao brandDao, AuthService authService) {
        this.productDao = productDao;
        this.brandDao = brandDao;
        this.authService = authService;
    }

    public List<Product> search(ProductFilter filter) {
        return productDao.findByFilter(filter);
    }

    public Product getById(Long id) {
        return productDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Товар не найден: id=" + id));
    }

    public Product create(Product product) {
        authService.requireRole(Role.ADMIN);
        validateProduct(product);
        return productDao.save(product);
    }

    public void update(Product product) {
        authService.requireRole(Role.ADMIN);
        if (product.getId() == null) {
            throw new ValidationException("Id товара обязателен для обновления");
        }
        getById(product.getId()); // check exists
        validateProduct(product);
        productDao.update(product);
    }

    public void delete(Long id) {
        authService.requireRole(Role.ADMIN);
        getById(id);
        productDao.deactivate(id);
    }

    public List<Brand> getAllBrands() {
        return brandDao.findAll();
    }

    private void validateProduct(Product p) {
        if (p.getName() == null || p.getName().isBlank()) {
            throw new ValidationException("Название товара обязательно");
        }
        if (p.getName().length() > 150) {
            throw new ValidationException("Название слишком длинное");
        }
        if (p.getBrandId() == null) {
            throw new ValidationException("Бренд обязателен");
        }
        if (p.getCategory() == null) {
            throw new ValidationException("Категория обязательна");
        }
        if (p.getColor() == null || !p.getColor().matches("\\p{L}[\\p{L} -]{1,49}")) {
            throw new ValidationException("Цвет: от 2 до 50 букв");
        }
        if (p.getSizeValue() == null || !p.getSizeValue().matches("XXS|XS|S|M|L|XL|XXL|XXXL|[1-6]\\d(\\.5)?")) {
            throw new ValidationException("Размер: XXS–XXXL или число от 10 до 69");
        }
        if (p.getPrice() == null || p.getPrice().signum() < 0 || p.getPrice().scale() > 2
                || p.getPrice().compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new ValidationException("Цена: неотрицательная, не более двух знаков после запятой");
        }
        if (p.getStockQuantity() < 0) {
            throw new ValidationException("Остаток не может быть отрицательным");
        }
        if (brandDao.findById(p.getBrandId()).isEmpty()) {
            throw new ValidationException("Бренд с id=" + p.getBrandId() + " не найден");
        }
    }
}
