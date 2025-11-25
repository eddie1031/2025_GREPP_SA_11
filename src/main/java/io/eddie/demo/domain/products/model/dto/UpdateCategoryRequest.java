package io.eddie.demo.domain.products.model.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateCategoryRequest(
        @NotBlank String name
) {
}
