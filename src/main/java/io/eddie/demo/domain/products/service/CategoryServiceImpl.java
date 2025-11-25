package io.eddie.demo.domain.products.service;

import io.eddie.demo.domain.products.model.dto.CategoryLevel;
import io.eddie.demo.domain.products.model.entity.Category;
import io.eddie.demo.domain.products.repository.CategoryJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryJpaRepository categoryJpaRepository;

    @Transactional(readOnly = true)
    public List<Category> findLargeCategories() {
        return categoryJpaRepository.findAllByLevel(CategoryLevel.LARGE);
    }

    @Transactional(readOnly = true)
    public List<Category> findMiddleCategories(String largeCode) {
        return categoryJpaRepository.findAllByParent_Code(largeCode);
    }

    @Transactional
    public Category create(String code, String name, CategoryLevel level, String parentCode) {

        Category parent = null;
        if (level == CategoryLevel.MIDDLE) {
            parent = categoryJpaRepository.findByCode(parentCode)
                    .orElseThrow(() -> new RuntimeException("상위 카테고리를 찾을 수 없습니다: " + parentCode));
        }
        Category category = new Category(name, level, parent);

        return categoryJpaRepository.save(category);
    }

    @Transactional(readOnly = true)
    public Category getByCode(String code) {
        return categoryJpaRepository.findByCode(code).orElseThrow();
    }

    @Transactional
    public Category updateName(String code, String name) {

        Category findCategory = categoryJpaRepository.findByCode(code).orElseThrow();
        findCategory.setName(name);

        return findCategory;
    }

    @Transactional
    public void delete(String code) {
        Category findCategory = categoryJpaRepository.findByCode(code).orElseThrow();
        categoryJpaRepository.delete(findCategory);
    }

}
