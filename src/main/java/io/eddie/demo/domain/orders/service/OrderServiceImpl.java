package io.eddie.demo.domain.orders.service;

import io.eddie.demo.domain.carts.model.entity.CartItem;
import io.eddie.demo.domain.carts.service.CartService;
import io.eddie.demo.domain.orders.model.entity.OrderItem;
import io.eddie.demo.domain.orders.model.entity.Orders;
import io.eddie.demo.domain.orders.model.vo.CreateOrderRequest;
import io.eddie.demo.domain.orders.model.vo.OrderState;
import io.eddie.demo.domain.orders.repository.OrderItemRepository;
import io.eddie.demo.domain.orders.repository.OrderRepository;
import io.eddie.demo.domain.payments.model.dto.PaymentRequest;
import io.eddie.demo.domain.payments.model.entity.Payment;
import io.eddie.demo.domain.payments.model.vo.PaymentType;
import io.eddie.demo.domain.payments.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    private final CartService cartService;

    @Override
    @Transactional
    public Orders createOrder(String accountCode, CreateOrderRequest request) {
        log.info("[ORDER-SERVICE] - 주문 생성 시작: 계정코드={}, 장바구니항목개수={}", accountCode, request.cartItemCodes().size());

        Orders order = Orders.builder()
                .accountCode(accountCode)
                .build();

        List<CartItem> targetItems = cartService.getItemsByCodes(request.cartItemCodes());

        if ( targetItems.isEmpty() ) {
            log.error("[ORDER-SERVICE] - 주문 생성 실패: 선택된 장바구니 항목 없음");
            throw new IllegalStateException("선택된 아이템이 없습니다");
        }

        List<OrderItem> orderItems = targetItems.stream()
                .map(i -> {
                    OrderItem item = OrderItem.builder()
                            .sellerCode(i.getSellerCode())
                            .productCode(i.getProductCode())
                            .productName(i.getProductName())
                            .productPrice(i.getProductPrice())
                            .quantity(i.getQuantity())
                            .build();

                    order.addItem(item);
                    return item;
                })
                .toList();

        orderRepository.save(order);
        log.info("[ORDER-SERVICE] - 주문 DB 저장 완료: 주문코드={}, 총금액={}", order.getCode(), order.getTotalPrice());

        orderItemRepository.saveAll(orderItems);
        log.info("[ORDER-SERVICE] - 주문 항목 저장 완료: 주문항목개수={}", orderItems.size());

        cartService.deleteItemsByCodes(request.cartItemCodes());
        log.info("[ORDER-SERVICE] - 장바구니 항목 삭제 완료: 계정코드={}, 주문코드={}", accountCode, order.getCode());

        return order;
    }

    @Override
    @Transactional(readOnly = true)
    public Orders getOrder(String accountCode, String orderCode) {
        log.info("[ORDER-SERVICE] - 주문 조회 시작: 계정코드={}, 주문코드={}", accountCode, orderCode);
        Orders order = orderRepository.findByAccountCodeAndCode(accountCode, orderCode)
                .orElseThrow(() -> {
                    log.error("[ORDER-SERVICE] - 주문 조회 실패: 존재하지 않는 주문, 계정코드={}, 주문코드={}", accountCode, orderCode);
                    return new IllegalArgumentException("주문을 찾을 수 없습니다.");
                });
        log.info("[ORDER-SERVICE] - 주문 조회 성공: 주문상태={}, 총금액={}", order.getOrderState(), order.getTotalPrice());
        return order;
    }

    @Override
    public Orders getOrderByCode(String code) {
        return orderRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("해당 주문을 찾을 수 없습니다."));
    }

    @Override
    @Transactional
    public Orders completeOrder(String accountCode, String orderCode) {
        log.info("[ORDER-SERVICE] - 주문 완료 처리 시작: 계정코드={}, 주문코드={}", accountCode, orderCode);
        Orders targetOrder = getOrder(accountCode, orderCode);
        targetOrder.complete();
        log.info("[ORDER-SERVICE] - 주문 완료 처리 성공: 주문코드={}, 변경된상태={}", orderCode, targetOrder.getOrderState());
        return targetOrder;
    }

    @Override
    @Transactional
    public Orders cancelOrder(String accountCode, String orderCode) {
        log.info("[ORDER-SERVICE] - 주문 취소 요청 시작: 계정코드={}, 주문코드={}", accountCode, orderCode);
        Orders order = getOrder(accountCode, orderCode);

        if ( order.getOrderState() == OrderState.CANCELLED ) {
            log.warn("[ORDER-SERVICE] - 주문 취소 실패: 이미 취소된 주문, 주문코드={}", orderCode);
            throw new IllegalStateException("이미 취소된 주문입니다.");
        }

        if ( order.getOrderState() == OrderState.PAID ) {
            log.warn("[ORDER-SERVICE] - 주문 취소 실패: 결제 완료 상태, 주문코드={}", orderCode);
            throw new IllegalStateException("결제가 완료된 주문입니다. 환불신청을 해주시기 바랍니다.");
        }

        order.cancel();
        log.info("[ORDER-SERVICE] - 주문 취소 완료: 주문코드={}, 변경된상태={}", orderCode, order.getOrderState());
        return order;

    }

    @Override
    @Transactional(readOnly = true)
    public Page<Orders> getOrders(String accountCode, Pageable pageable) {
        log.info("[ORDER-SERVICE] - 주문 목록 조회 시작: 계정코드={}, 페이지={}, 크기={}", accountCode, pageable.getPageNumber(), pageable.getPageSize());
        Page<Orders> orders = orderRepository.findAllByAccountCode(accountCode, pageable);
        log.info("[ORDER-SERVICE] - 주문 목록 조회 완료: 조회건수={}, 전체페이지={}", orders.getContent().size(), orders.getTotalPages());
        return orders;
    }

    @Override
    public Slice<OrderItem> findAllEligibleSettlements(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable) {
        log.info("[ORDER-SERVICE] - 정산 대상 조회 시작: 시작일={}, 종료일={}", startDate, endDate);
        Slice<OrderItem> items = orderItemRepository.findAllEligibleSettlements(startDate, endDate, pageable);
        log.info("[ORDER-SERVICE] - 정산 대상 조회 완료: 조회건수={}, 다음페이지존재={}", items.getContent().size(), items.hasNext());
        return items;
    }

}

