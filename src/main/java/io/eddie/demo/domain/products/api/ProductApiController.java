package io.eddie.demo.domain.products.api;

import io.eddie.core.model.web.BaseResponse;
import io.eddie.core.model.web.PageResponse;
import io.eddie.demo.domain.products.mapper.ProductMapper;
import io.eddie.demo.domain.products.model.dto.ProductDescription;
import io.eddie.demo.domain.products.model.dto.ProductSuggestionRequest;
import io.eddie.demo.domain.products.model.dto.UpsertProductRequest;
import io.eddie.demo.domain.products.model.entity.Product;
import io.eddie.demo.domain.products.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/products")
public class ProductApiController {

    private final ProductService productService;

    @GetMapping("/suggestions")
    public BaseResponse<List<String>> fetchSuggestions(
            ProductSuggestionRequest request
    ) {
        log.info("[PRODUCT] - 상품 자동완성 요청 수신: 검색어={}, 제한개수={}", request.prefix(), request.limit());

        List<String> suggestions = productService.getSuggestions(
                request.prefix(),
                request.limit()
        );

        log.info("[PRODUCT] - 상품 자동완성 조회 완료: 결과개수={}", suggestions.size());
        return new BaseResponse<>(
                suggestions,
                "성공적으로 불러왔습니다."
        );
    }

    @GetMapping
    public PageResponse<List<ProductDescription>> getProducts(
            @PageableDefault Pageable pageable
    ) {
        log.info("[PRODUCT] - 상품 목록 조회 요청 수신: 페이지={}, 크기={}", pageable.getPageNumber(), pageable.getPageSize());
        Page<Product> result = productService.getProducts(pageable);
        log.info("[PRODUCT] - 상품 목록 조회 완료: 조회건수={}, 전체페이지={}", result.getContent().size(), result.getTotalPages());
        return new PageResponse<>(
                pageable.getPageNumber(),
                result.getTotalPages(),
                pageable.getPageSize(),
                result.hasNext(),
                result.map(ProductMapper::toDescription)
                        .toList()
        );
    }

    @GetMapping("/{code}")
    public BaseResponse<ProductDescription> getDescription(
            @PathVariable String code
    ) {
        log.info("[PRODUCT] - 상품 상세 조회 요청 수신: 상품코드={}", code);
        Product product = productService.getByCode(code);
        log.info("[PRODUCT] - 상품 상세 조회 성공: 상품명={}, 가격={}", product.getName(), product.getPrice());
        return new BaseResponse<>(
                ProductMapper.toDescription(product),
                "상품을 성공적으로 조회하였습니다."
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<ProductDescription> create(
            @RequestBody @Valid UpsertProductRequest request,
            @RequestHeader("X-CODE") String accountCode

    ) {
        log.info("[PRODUCT] - 상품 등록 요청 수신: 계정코드={}, 상품명={}, 가격={}", accountCode, request.name(), request.price());
        Product saved = productService.save(accountCode, request);
        log.info("[PRODUCT] - 상품 등록 완료: 상품코드={}, 상품명={}", saved.getCode(), saved.getName());
        return new BaseResponse<>(
                ProductMapper.toDescription(saved),
                "상품을 성공적으로 등록하였습니다."
        );
    }

    @PatchMapping("/{code}")
    public BaseResponse<ProductDescription> update(
            @PathVariable String code,
            @RequestBody @Valid UpsertProductRequest request,
            @RequestHeader("X-CODE") String accountCode
    ) {
        log.info("[PRODUCT] - 상품 수정 요청 수신: 계정코드={}, 상품코드={}", accountCode, code);
        Product updated = productService.update(accountCode, code, request);
        log.info("[PRODUCT] - 상품 수정 완료: 상품코드={}, 상품명={}", updated.getCode(), updated.getName());
        return new BaseResponse<>(
                ProductMapper.toDescription(updated),
                "상품을 성공적으로 수정하였습니다."
        );
    }

    @DeleteMapping("/{code}")
    public BaseResponse<String> delete(
            @PathVariable String code,
            @RequestHeader("X-CODE") String accountCode
    ) {
        log.info("[PRODUCT] - 상품 삭제 요청 수신: 계정코드={}, 상품코드={}", accountCode, code);
        String deleted = productService.delete(accountCode, code);
        log.info("[PRODUCT] - 상품 삭제 완료: 삭제된상품코드={}", deleted);
        return new BaseResponse<>(
                deleted,
                "상품을 성공적으로 삭제하였습니다."
        );
    }

    @GetMapping("/search")
    public PageResponse<List<ProductDescription>> search(
            String q,
            Pageable pageable
    ) {
        log.info("[PRODUCT] - 상품 검색 요청 수신: 검색어={}, 페이지={}, 크기={}", q, pageable.getPageNumber(), pageable.getPageSize());
        Page<ProductDescription> result = productService.search(q, pageable);
        log.info("[PRODUCT] - 상품 검색 완료: 검색어={}, 조회건수={}, 전체페이지={}", q, result.getContent().size(), result.getTotalPages());
        return new PageResponse<>(
                result.getNumber(),
                result.getTotalPages(),
                result.getSize(),
                result.hasNext(),
                result.getContent()
        );
    }

}
