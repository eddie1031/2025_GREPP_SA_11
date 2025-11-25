package io.eddie.demo.domain.products.service;

import io.eddie.demo.domain.products.mapper.ProductMapper;
import io.eddie.demo.domain.products.model.dto.ProductDescription;
import io.eddie.demo.domain.products.model.dto.UpsertProductRequest;
import io.eddie.demo.domain.products.model.entity.Product;
import io.eddie.demo.domain.products.model.entity.ProductDocumentEntity;
import io.eddie.demo.domain.products.repository.ProductElasticRepository;
import io.eddie.demo.domain.products.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.SearchPage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductElasticRepository elasticRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Product save(String accountCode, UpsertProductRequest request) {
        log.info("[PRODUCT-SERVICE] - 상품 등록 시작: 계정코드={}, 상품명={}, 가격={}", accountCode, request.name(), request.price());

        Product product = Product.builder()
                .accountCode(accountCode)
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .build();

        Product savedProduct = productRepository.save(product);
        log.info("[PRODUCT-SERVICE] - 상품 DB 저장 완료: 상품코드={}, 상품명={}", savedProduct.getCode(), savedProduct.getName());

        ProductDocumentEntity document = ProductMapper.toDocument(savedProduct);
        elasticRepository.save(document);
        log.info("[PRODUCT-SERVICE] - 상품 ElasticSearch 색인 완료: 상품코드={}", savedProduct.getCode());

        return savedProduct;

    }

    @Override
    @Transactional(readOnly = true)
    public Product getByCode(String code) {
        log.info("[PRODUCT-SERVICE] - 상품 조회 시작: 상품코드={}", code);
        Product product = productRepository.findByCode(code)
                .orElseThrow(() -> {
                    log.error("[PRODUCT-SERVICE] - 상품 조회 실패: 존재하지 않는 상품코드={}", code);
                    return new IllegalArgumentException("해당 상품은 존재하지 않습니다.");
                });
        log.info("[PRODUCT-SERVICE] - 상품 조회 성공: 상품명={}, 가격={}", product.getName(), product.getPrice());
        return product;
    }

    @Override
    @Transactional
    public Product update(String accountCode, String productCode, UpsertProductRequest request) {
        log.info("[PRODUCT-SERVICE] - 상품 수정 시작: 계정코드={}, 상품코드={}", accountCode, productCode);

        Product findProduct = productRepository.findOwnerProductByCode(productCode, accountCode)
                .orElseThrow(() -> {
                    log.error("[PRODUCT-SERVICE] - 상품 수정 실패: 존재하지 않거나 권한 없음, 상품코드={}, 계정코드={}", productCode, accountCode);
                    return new IllegalStateException("해당 상품은 존재하지 않습니다");
                });

        findProduct.update(request.name(), request.description(), request.price());
        log.info("[PRODUCT-SERVICE] - 상품 수정 완료: 상품코드={}, 수정된상품명={}", productCode, findProduct.getName());

        return findProduct;

    }

    @Override
    @Transactional
    public String delete(String accountCode, String productCode) {
        log.info("[PRODUCT-SERVICE] - 상품 삭제 시작: 계정코드={}, 상품코드={}", accountCode, productCode);

        Product targetProduct = productRepository.findOwnerProductByCode(productCode, accountCode)
                .orElseThrow(() -> {
                    log.error("[PRODUCT-SERVICE] - 상품 삭제 실패: 존재하지 않거나 권한 없음, 상품코드={}, 계정코드={}", productCode, accountCode);
                    return new IllegalStateException("해당 상품은 존재하지 않습니다");
                });

        targetProduct.delete();
        log.info("[PRODUCT-SERVICE] - 상품 삭제 완료: 상품코드={}, 상품명={}", targetProduct.getCode(), targetProduct.getName());

        return targetProduct.getCode();
    }

    @Override
    public Page<Product> getProducts(Pageable pageable) {
        log.info("[PRODUCT-SERVICE] - 상품 목록 조회 시작: 페이지={}, 크기={}", pageable.getPageNumber(), pageable.getPageSize());
        Page<Product> products = productRepository.findProducts(pageable);
        log.info("[PRODUCT-SERVICE] - 상품 목록 조회 완료: 조회건수={}, 전체페이지={}", products.getContent().size(), products.getTotalPages());
        return products;
    }

    @Override
    public List<String> getSuggestions(String prefix, Integer limit) {
        log.info("[PRODUCT-SERVICE] - 상품 자동완성 조회 시작: 검색어={}, 제한개수={}", prefix, limit);
        SearchHits<ProductDocumentEntity> searchHits = elasticRepository.autoComplete(prefix);

        log.info("[PRODUCT-SERVICE] - ElasticSearch 자동완성 조회 완료: 전체결과개수={}", searchHits.getTotalHits());

        List<String> suggestions = searchHits.stream()
                .map(SearchHit::getContent)
                .map(ProductDocumentEntity::getName)
                .distinct()
                .toList();

        log.info("[PRODUCT-SERVICE] - 자동완성 결과 처리 완료: 중복제거후개수={}", suggestions.size());
        return suggestions;
    }

    @Override
    public Page<ProductDescription> search(String query, Pageable pageable) {
        log.info("[PRODUCT-SERVICE] - 상품 검색 시작: 검색어={}, 페이지={}, 크기={}", query, pageable.getPageNumber(), pageable.getPageSize());

        SearchPage<ProductDocumentEntity> searchPage = elasticRepository.search(query, pageable);

        log.info("[PRODUCT-SERVICE] - ElasticSearch 검색 완료: 전체결과개수={}, 전체페이지={}",
                searchPage.getTotalElements(),
                searchPage.getTotalPages());

        List<ProductDescription> productDescriptions = searchPage.getSearchHits()
                .stream()
                .map(SearchHit::getContent)
                .map(ProductMapper::toDescription)
                .toList();

        log.info("[PRODUCT-SERVICE] - 상품 검색 결과 변환 완료: 변환된결과개수={}", productDescriptions.size());
        return new PageImpl<>(productDescriptions, pageable, searchPage.getTotalElements());

    }


}
