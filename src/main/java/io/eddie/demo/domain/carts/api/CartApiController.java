package io.eddie.demo.domain.carts.api;

import io.eddie.core.model.web.BaseResponse;
import io.eddie.demo.domain.carts.mapper.CartMapper;
import io.eddie.demo.domain.carts.model.dto.CartDescription;
import io.eddie.demo.domain.carts.model.dto.CartItemDescription;
import io.eddie.demo.domain.carts.model.entity.Cart;
import io.eddie.demo.domain.carts.model.entity.CartItem;
import io.eddie.demo.domain.carts.model.vo.CreateCartItemRequest;
import io.eddie.demo.domain.carts.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/carts")
@lombok.extern.slf4j.Slf4j
public class CartApiController {

    private final CartService cartService;

    @GetMapping
    public BaseResponse<CartDescription> getDescription(
            @RequestHeader("X-CODE") String accountCode
    ) {
        log.info("[CART] - 장바구니 조회 요청 수신: 계정코드={}", accountCode);
        Cart cart = cartService.getByAccountCode(accountCode);
        log.info("[CART] - 장바구니 조회 성공: 계정코드={}", accountCode);
        return new BaseResponse<>(
                CartMapper.toCartDescription(cart),
                "장바구니를 성공적으로 조회하였습니다"
        );
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<CartItemDescription> appendItem(
            @RequestHeader("X-CODE") String accountCode,
            @RequestBody @Valid CreateCartItemRequest request
    ) {
        log.info("[CART] - 장바구니 항목 추가 요청 수신: 계정코드={}, 요청본문 수신됨", accountCode);
        CartItem cartItem = cartService.appendItem(accountCode, request);
        log.info("[CART] - 장바구니 항목 추가 성공: 계정코드={}", accountCode);
        return new BaseResponse<>(
                CartMapper.toCartItemDescription(cartItem),
                "장바구니에 항목이 성공적으로 추가되었습니다."
        );
    }

    @DeleteMapping("/items/{itemCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public BaseResponse<Void> deleteItem(
            @RequestHeader("X-CODE") String accountCode,
            @PathVariable String itemCode
    ) {
        log.info("[CART] - 장바구니 항목 삭제 요청 수신: 계정코드={}, 항목코드={}", accountCode, itemCode);
        cartService.deleteItem(accountCode, itemCode);
        log.info("[CART] - 장바구니 항목 삭제 성공: 계정코드={}, 항목코드={}", accountCode, itemCode);
        return new BaseResponse<>(
                null,
                "장바구니에 항목이 성공적으로 삭제되었습니다."
        );
    }

    @PatchMapping("/items/{itemCode}/increase")
    public BaseResponse<CartItemDescription> increaseQuantity(
            @RequestHeader("X-CODE") String accountCode,
            @PathVariable String itemCode
    ) {
        log.info("[CART] - 장바구니 수량 증가 요청 수신: 계정코드={}, 항목코드={}", accountCode, itemCode);
        CartItem cartItem = cartService.increaseQuantity(accountCode, itemCode);
        log.info("[CART] - 장바구니 수량 증가 성공: 계정코드={}, 항목코드={}", accountCode, itemCode);
        return new BaseResponse<>(
                CartMapper.toCartItemDescription(cartItem),
                "장바구니 항목 갯수가 성공적으로 증가하였습니다."
        );
    }

    @PatchMapping("/items/{itemCode}/decrease")
    public BaseResponse<CartItemDescription> decreaseQuantity(
            @RequestHeader("X-CODE") String accountCode,
            @PathVariable String itemCode
    ) {
        log.info("[CART] - 장바구니 수량 감소 요청 수신: 계정코드={}, 항목코드={}", accountCode, itemCode);
        CartItem cartItem = cartService.decreaseQuantity(accountCode, itemCode);
        log.info("[CART] - 장바구니 수량 감소 성공: 계정코드={}, 항목코드={}", accountCode, itemCode);
        return new BaseResponse<>(
                CartMapper.toCartItemDescription(cartItem),
                "장바구니 항목 갯수가 성공적으로 감소되었습니다."
        );
    }

}
