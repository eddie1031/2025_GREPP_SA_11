package io.eddie.aiservice.mapper;

import io.eddie.aiservice.model.RecommendedProductDescription;
import org.springframework.ai.document.Document;

import java.util.Map;

public class RecommendationMapper {

    public static RecommendedProductDescription toRecommendedProductDescription(Document doc) {
        Map<String, Object> meta = doc.getMetadata();

        return new RecommendedProductDescription(
                (String) meta.get("productCode"),
                (String) meta.get("productName"),
                (String) meta.get("categoryLargeCode"),
                (String) meta.get("categoryLargeName"),
                (String) meta.get("categoryMiddleCode"),
                (String) meta.get("categoryMiddleName"),
                ((Number) meta.get("productPrice")).intValue(),
                "유사도 점수: " + String.format("%.2f", doc.getScore())
        );
    }

}
