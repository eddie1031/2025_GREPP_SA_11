package io.eddie.demo.domain.products.api;

import io.eddie.core.model.web.BaseResponse;
import io.eddie.demo.domain.products.model.dto.CreateCategoryRequest;
import io.eddie.demo.domain.products.model.dto.UpdateCategoryRequest;
import io.eddie.demo.domain.products.model.entity.Category;
import io.eddie.demo.domain.products.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/categories")
public class CategoryApiController {

    private final CategoryService categoryApplication;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<Category> create(@RequestBody @Valid CreateCategoryRequest request) {
        Category created = categoryApplication.create(request.code(), request.name(), request.level(), request.parentCode());
        return new BaseResponse<>(created, "카테고리가 성공적으로 생성되었습니다.");
    }

    @GetMapping("/{code}")
    public BaseResponse<Category> get(@PathVariable String code) {
        return new BaseResponse<>(categoryApplication.getByCode(code), "카테고리를 성공적으로 조회하였습니다.");
    }

    @PatchMapping("/{code}")
    public BaseResponse<Category> update(@PathVariable String code, @RequestBody @Valid UpdateCategoryRequest request) {
        Category updated = categoryApplication.updateName(code, request.name());
        return new BaseResponse<>(updated, "카테고리가 성공적으로 수정되었습니다.");
    }

    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public BaseResponse<Void> delete(@PathVariable String code) {
        categoryApplication.delete(code);
        return new BaseResponse<>(null, "카테고리가 성공적으로 삭제되었습니다.");
    }

    @GetMapping("/large")
    public BaseResponse<List<Category>> getLargeCategories() {
        return new BaseResponse<>(categoryApplication.findLargeCategories(), "카테고리(대분류) 목록을 성공적으로 조회하였습니다.");
    }

    @GetMapping("/{largeCode}/middle")
    public BaseResponse<List<Category>> getMiddleCategories(@PathVariable String largeCode) {
        return new BaseResponse<>(categoryApplication.findMiddleCategories(largeCode), "카테고리(중분류) 목록을 성공적으로 조회하였습니다.");
    }

}
