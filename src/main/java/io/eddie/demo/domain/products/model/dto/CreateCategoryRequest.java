package io.eddie.demo.domain.products.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateCategoryRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotNull CategoryLevel level,
        String parentCode
) {
}
