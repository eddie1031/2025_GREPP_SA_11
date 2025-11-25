package io.eddie.demo.domain.orders.api;

import io.eddie.core.model.web.BaseResponse;
import io.eddie.demo.domain.orders.mapper.OrderMapper;
import io.eddie.demo.domain.orders.model.dto.OrderDescription;
import io.eddie.demo.domain.orders.model.entity.Orders;
import io.eddie.demo.domain.orders.model.vo.CreateOrderRequest;
import io.eddie.demo.domain.orders.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/orders")
public class OrderApiController {

    private final OrderService orderService;

    @PostMapping
    public BaseResponse<OrderDescription> create(
            @RequestHeader("X-CODE") String accountCode,
            @RequestBody @Valid CreateOrderRequest request
    ) {
        log.info("[ORDER] - 주문 생성 요청 수신: 계정코드={}, 요청본문 수신됨", accountCode);
        Orders order = orderService.createOrder(accountCode, request);
        log.info("[ORDER] - 주문 생성 완료: 계정코드={}, 주문코드={}, 총금액={}", accountCode, order.getCode(), order.getTotalPrice());
        return new BaseResponse<>(
                OrderMapper.toOrderDescription(order),
                "성공적으로 주문되었습니다."
        );

    }

    @GetMapping("/{orderCode}")
    public BaseResponse<OrderDescription> getDescription(
            @RequestHeader("X-CODE") String accountCode,
            @PathVariable String orderCode
    ) {
        log.info("[ORDER] - 주문 조회 요청 수신: 계정코드={}, 주문코드={}", accountCode, orderCode);
        Orders order = orderService.getOrder(accountCode, orderCode);
        log.info("[ORDER] - 주문 조회 성공: 계정코드={}, 주문코드={}, 주문상태={}", accountCode, orderCode, order.getOrderState());
        return new BaseResponse<>(
                OrderMapper.toOrderDescription(order),
                "주문이 성공적으로 조회되었습니다."
        );

    }


}
