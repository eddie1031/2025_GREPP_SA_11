package io.eddie.aiservice.model;

public record RecommendedProductDescription(
        String productCode,
        String productName,
        String categoryLargeCode,
        String categoryLargeName,
        String categoryMiddleCode,
        String categoryMiddleName,
        Integer productPrice,
        String reason
) {
}
