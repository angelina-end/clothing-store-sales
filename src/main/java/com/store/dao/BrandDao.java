package com.store.dao;

import com.store.model.Brand;

import java.util.List;
import java.util.Optional;

public interface BrandDao {
    List<Brand> findAll();

    Optional<Brand> findById(Long id);
}
