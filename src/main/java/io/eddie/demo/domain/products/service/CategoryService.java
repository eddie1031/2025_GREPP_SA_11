package io.eddie.demo.domain.products.service;

import io.eddie.demo.domain.products.model.dto.CategoryLevel;
import io.eddie.demo.domain.products.model.entity.Category;

import java.util.List;

public interface CategoryService {

    List<Category> findLargeCategories();

    List<Category> findMiddleCategories(String largeCode);

    Category create(String code, String name, CategoryLevel level, String parentCode);

    Category getByCode(String code);
    Category updateName(String code, String name);

    void delete(String code);

}
