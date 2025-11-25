package io.eddie.aiservice.api;

import io.eddie.aiservice.model.ProductDescription;
import io.eddie.aiservice.model.RecommendItemRequest;
import io.eddie.aiservice.model.RecommendedProductDescription;
import io.eddie.aiservice.service.RecommendationService;
import io.eddie.core.model.web.BaseResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    @PostMapping("/recommend")
    public BaseResponse<List<RecommendedProductDescription>> recommendByCart(
            @RequestBody @Valid RecommendItemRequest req) {

        List<RecommendedProductDescription> recommendations = recommendationService.recommendByCart(req);

        return new BaseResponse<>(recommendations, "추천목록이 성공적으로 생성되었습니다.");

    }

    @PostMapping("/embedding")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<Void> embedding(
            @RequestBody ProductDescription productDescription
    ) {
        recommendationService.upsert(productDescription);
        return new BaseResponse<>(
                null,
                "성공적으로 등록되었습니다."
        );
    }

}
