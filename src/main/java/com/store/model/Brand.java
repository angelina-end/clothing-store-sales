package com.store.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Brand {
    private Long id;
    private String name;
    private String country;
    private LocalDateTime createdAt;

    public Brand() {
    }

    public Brand(Long id, String name, String country, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.country = country;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {//Метод equals определяет, равны ли два объекта. по id
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Brand brand = (Brand) o;//приведение типа (cast): говорим компилятору, что o — это Brand, и сохраняем в переменную brand.
        return Objects.equals(id, brand.id);//сравниваем id двух объектов через Objects.equals
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }//hashCode — метод, возвращающий хеш-код (целое число) объекта.(для коллекции)

    @Override
    public String toString() {
        return name;
    }//toString — метод, возвращающий строковое представление объекта.
}
