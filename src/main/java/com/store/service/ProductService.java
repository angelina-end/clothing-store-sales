package com.store.service;

import com.store.dto.ProductFilter;
import com.store.model.Brand;
import com.store.model.Product;
import java.util.List;

public interface ProductService {
    List<Product> search(ProductFilter filter);

    Product getById(Long id);

    Product create(Product product);

    void update(Product product);

    void delete(Long id);

    List<Brand> getAllBrands();
}
