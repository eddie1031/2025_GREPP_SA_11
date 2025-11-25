package io.eddie.demo.domain.products.repository;

import io.eddie.demo.domain.products.model.dto.CategoryLevel;
import io.eddie.demo.domain.products.model.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryJpaRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByLevel(CategoryLevel level);
    List<Category> findAllByParent_Code(String parentCode);

    Optional<Category> findByCode(String code);

}
