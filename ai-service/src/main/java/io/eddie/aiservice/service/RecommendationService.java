package io.eddie.aiservice.service;

import io.eddie.aiservice.mapper.RecommendationMapper;
import io.eddie.aiservice.model.ProductDescription;
import io.eddie.aiservice.model.RecommendItemRequest;
import io.eddie.aiservice.model.RecommendedProductDescription;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public void upsert(ProductDescription d) {

        String content = """
                상품명: %s
                설명: %s
                카테고리: %s > %s
                가격: %d원
                """.formatted(
                d.productName(),
                d.productDescription(),
                d.categoryLargeName(),
                d.categoryMiddleName(),
                d.productPrice()
        );

        Map<String, Object> meta = new HashMap<>();
        meta.put("productCode", d.productCode());
        meta.put("productName", d.productName());
        meta.put("categoryLargeCode", d.categoryLargeCode());
        meta.put("categoryLargeName", d.categoryLargeName());
        meta.put("categoryMiddleCode", d.categoryMiddleCode());
        meta.put("categoryMiddleName", d.categoryMiddleName());
        meta.put("productPrice", d.productPrice());

        Document doc = Document.builder()
                .id(d.productCode())
                .text(content)
                .metadata(meta)
                .build();

        vectorStore.add(List.of(doc));

    }

    public List<RecommendedProductDescription> recommendByCart(RecommendItemRequest request) {

        List<String> cartItemCodes = request.cartItems()
                .stream()
                .map(ProductDescription::productCode)
                .toList();

        String cartSummary = buildCartSummary(request.cartItems());
        String searchQuery = generateSearchQuery(cartSummary);

        List<Document> similarDocs = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(searchQuery)
                        .topK(15)
                        .build()
        );

        List<RecommendedProductDescription> recommendations = similarDocs.stream()
                .filter(doc -> {
                    String productCode = doc.getMetadata().get("productCode").toString();
                    return !cartItemCodes.contains(productCode);
                })
                .limit(5)
                .map(RecommendationMapper::toRecommendedProductDescription)
                .toList();

        return recommendations;
    }

    private String buildCartSummary(List<ProductDescription> cartItems) {
        if (cartItems == null || cartItems.isEmpty()) {
            return "장바구니가 비어있습니다.";
        }

        StringBuilder summary = new StringBuilder();
        summary.append("장바구니 상품 목록:\n");

        for (int i = 0; i < cartItems.size(); i++) {
            ProductDescription item = cartItems.get(i);
            summary.append(String.format("%d. %s - %s > %s (가격: %,d원)\n",
                    i + 1,
                    item.productName(),
                    item.categoryLargeName(),
                    item.categoryMiddleName(),
                    item.productPrice()
            ));
        }

        return summary.toString();
    }

    private String generateSearchQuery(String cartSummary) {
        String prompt = """
                당신은 상품 추천 전문가입니다.
                사용자의 장바구니를 분석하여 추가 구매 가능성이 높은 상품을 찾기 위한 검색 키워드를 생성하세요.
                
                %s
                
                위 장바구니를 분석하여 다음 조건을 만족하는 검색 키워드를 한 줄로 작성하세요:
                
                [필수 조건]
                1. 장바구니에 있는 상품들과 '정확히 같은 카테고리'의 다른 상품을 찾아야 함
                2. 장바구니 상품의 카테고리 정보(대분류 > 중분류)를 반드시 키워드에 포함
                3. 예: 장바구니에 "패션 > 남성의류"가 있으면 → "남성 의류", "남성 패션" 같은 키워드 사용
                4. 예: 장바구니에 "패션 > 신발"이 있으면 → "운동화", "스니커즈" 같은 키워드 사용
                5. 구체적인 상품 특성을 포함하되 벡터 검색에 최적화
                6. 반드시 50자 이내로 작성
                7. 어떠한 설명이나 부가 텍스트 없이 오직 검색 키워드만 출력
                
                [출력 예시]
                장바구니: 패션 > 남성의류 → 남성 캐주얼 셔츠 면 소재 데일리
                장바구니: 패션 > 신발 → 운동화 스니커즈 캔버스 가죽 데일리
                장바구니: 전자기기 > 오디오 → 무선 블루투스 이어폰 가성비 스포츠용
                
                검색 키워드:""".formatted(cartSummary);

        String response = chatClient.prompt()
                .user(prompt)
                .call()
                .content();

        return response.trim();
    }

}