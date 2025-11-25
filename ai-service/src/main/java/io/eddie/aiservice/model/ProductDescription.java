package io.eddie.aiservice.model;

public record ProductDescription(
        String productCode,
        String productName,
        String productDescription,
        Integer productPrice,
        String categoryLargeCode,
        String categoryLargeName,
        String categoryMiddleCode,
        String categoryMiddleName
) {
}
