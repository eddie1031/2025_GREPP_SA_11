package io.eddie.demo.domain.payments.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.eddie.demo.domain.deposits.model.entity.Deposit;
import io.eddie.demo.domain.deposits.model.entity.DepositHistory;
import io.eddie.demo.domain.deposits.service.DepositService;
import io.eddie.demo.domain.orders.model.entity.Orders;
import io.eddie.demo.domain.orders.service.OrderService;
import io.eddie.demo.domain.payments.model.dto.PaymentRequest;
import io.eddie.demo.domain.payments.model.entity.Payment;
import io.eddie.demo.domain.payments.model.vo.*;
import io.eddie.demo.domain.payments.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;


@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final ObjectMapper om;

    private final OrderService orderService;
    private final DepositService depositService;
    private final PaymentRepository paymentRepository;

    @Value("${custom.payments.toss.secrets}")
    private String tossPaymentSecrets;

    @Value("${custom.payments.toss.confirm-url}")
    private String tossPaymentConfirmUrl;

    @Override
    @Transactional
    public Payment process(String accountCode, PaymentConfirmRequest request) {
        log.info("[PAYMENT-SERVICE] - 결제 프로세스 시작: 계정코드={}, 주문코드={}, 예치금사용={}", accountCode, request.orderCode(), request.useDeposit());

        if (request.useDeposit()) {
            log.info("[PAYMENT-SERVICE] - 예치금 결제 우선 처리: 계정코드={}", accountCode);
            Payment depositPayment = pay(getPaymentRequest(accountCode, PaymentType.DEPOSIT, request));

            if (request.amount() > 0) {
                log.info("[PAYMENT-SERVICE] - 잔액 부족, TOSS 결제 추가 진행: 잔액={}", request.amount());
                return pay(getPaymentRequest(accountCode, PaymentType.TOSS_PAYMENT, request));
            }

            log.info("[PAYMENT-SERVICE] - 예치금 결제 완료: 결제코드={}", depositPayment.getCode());
            return depositPayment;

        }

        log.info("[PAYMENT-SERVICE] - TOSS 결제 진행: 계정코드={}", accountCode);
        return pay(getPaymentRequest(accountCode, PaymentType.TOSS_PAYMENT, request));

    }

    private PaymentRequest getPaymentRequest(String accountCode, PaymentType type, PaymentConfirmRequest request) {
        return new PaymentRequest(accountCode, type, request.paymentKey(), request.orderCode(), request.amount());
    }

    @Override
    @Transactional
    public Payment pay(PaymentRequest request) {
        log.info("[PAYMENT-SERVICE] - 결제 실행: 계정코드={}, 결제타입={}, 주문코드={}, 금액={}",
                request.getAccountCode(), request.getPaymentType(), request.getOrderCode(), request.getAmount());

        Payment payment;

        if (request.getPaymentType() == PaymentType.DEPOSIT) {
            payment = handleDepositPayment(request.getAccountCode(), request.getOrderCode(), request.getAmount());
        } else if (request.getPaymentType() == PaymentType.TOSS_PAYMENT) {
            payment = handleTossPayment(request.getAccountCode(), request.getOrderCode(), request.getPaymentKey(), request.getAmount());
        } else {
            log.error("[PAYMENT-SERVICE] - 결제 실패: 지원하지 않는 결제타입={}", request.getPaymentType());
            throw new UnsupportedOperationException("결제 형식이 잘못되었습니다.");
        }

        log.info("[PAYMENT-SERVICE] - 결제 실행 완료: 결제코드={}, 결제상태={}", payment.getCode(), payment.getPaymentStatus());
        return payment;

    }

    private Payment handleDepositPayment(String accountCode, String orderCode, Long amount) {
        log.info("[PAYMENT-SERVICE] - 예치금 결제 처리 시작: 계정코드={}, 주문코드={}, 결제금액={}", accountCode, orderCode, amount);

        Deposit deposit = depositService.getByAccountCode(accountCode);
        log.info("[PAYMENT-SERVICE] - 예치금 잔액 조회: 계정코드={}, 현재잔액={}", accountCode, deposit.getBalance());

        if (amount > deposit.getBalance()) {
            log.error("[PAYMENT-SERVICE] - 예치금 결제 실패: 잔액 부족, 필요금액={}, 현재잔액={}", amount, deposit.getBalance());
            throw new IllegalStateException("잔액이 충분하지 않습니다.");
        }

        DepositHistory history = depositService.withdraw(accountCode, DepositHistory.DepositHistoryType.PAYMENT_INTERNAL, amount);
        log.info("[PAYMENT-SERVICE] - 예치금 차감 완료: 예치금내역코드={}, 차감금액={}", history.getCode(), amount);

        Payment payment = Payment.builder()
                .accountCode(accountCode)
                .orderCode(orderCode)
                .amount(amount)
                .depositHistoryCode(history.getCode())
                .build();

        payment.setPaymentStatus(PaymentStatus.PAYMENT_COMPLETED);
        orderService.completeOrder(accountCode, orderCode);

        Payment savedPayment = paymentRepository.save(payment);
        log.info("[PAYMENT-SERVICE] - 예치금 결제 완료: 결제코드={}, 결제상태={}", savedPayment.getCode(), savedPayment.getPaymentStatus());
        return savedPayment;

    }

    private Payment handleTossPayment(String accountCode, String orderCode, String paymentKey, Long amount) {
        log.info("[PAYMENT-SERVICE] - TOSS 결제 처리 시작: 계정코드={}, 주문코드={}, 결제키={}, 금액={}", accountCode, orderCode, paymentKey, amount);

        boolean result = processTossPayment(new TossPaymentsRequest(paymentKey, orderCode, amount.toString()));

        if (!result) {
            log.error("[PAYMENT-SERVICE] - TOSS 결제 실패: 주문코드={}, 결제키={}", orderCode, paymentKey);
            throw new IllegalStateException("토스페이먼츠 결제에 실패하였습니다.");
        }

        log.info("[PAYMENT-SERVICE] - TOSS 결제 승인 성공, 예치금 충전 시작: 계정코드={}, 충전금액={}", accountCode, amount);

        depositService.charge(accountCode, DepositHistory.DepositHistoryType.CHARGE_TOSS, amount);
        DepositHistory history = depositService.withdraw(accountCode, DepositHistory.DepositHistoryType.PAYMENT_TOSS, amount);
        log.info("[PAYMENT-SERVICE] - 예치금 충전 및 차감 완료: 예치금내역코드={}", history.getCode());

        Payment payment = Payment.builder()
                .accountCode(accountCode)
                .orderCode(orderCode)
                .amount(amount)
                .depositHistoryCode(history.getCode())
                .build();

        payment.setPaymentStatus(PaymentStatus.PAYMENT_COMPLETED);
        orderService.completeOrder(accountCode, orderCode);

        Payment savedPayment = paymentRepository.save(payment);
        log.info("[PAYMENT-SERVICE] - TOSS 결제 처리 완료: 결제코드={}, 결제상태={}", savedPayment.getCode(), savedPayment.getPaymentStatus());
        return savedPayment;

    }

    @Override
    @Transactional
    public Payment refund(String accountCode, PaymentRequest request) {
        log.info("[PAYMENT-SERVICE] - 환불 처리 시작: 계정코드={}, 주문코드={}", accountCode, request.getOrderCode());

        Payment payment = paymentRepository.findByOrderCode(request.getOrderCode())
                .orElseThrow(() -> {
                    log.error("[PAYMENT-SERVICE] - 환불 실패: 존재하지 않는 결제내역, 주문코드={}", request.getOrderCode());
                    return new IllegalArgumentException("결제 내역을 찾을 수 없습니다.");
                });

        if (!payment.canRevoke()) {
            log.warn("[PAYMENT-SERVICE] - 환불 실패: 환불 불가능 상태, 결제코드={}, 결제상태={}", payment.getCode(), payment.getPaymentStatus());
            throw new IllegalStateException("환불할 수 없는 상태입니다.");
        }

        Orders order = orderService.getOrder(accountCode, request.getOrderCode());
        log.info("[PAYMENT-SERVICE] - 환불 금액 확인: 주문코드={}, 환불금액={}", request.getOrderCode(), order.getTotalPrice());

        depositService.refund(accountCode, DepositHistory.DepositHistoryType.REFUND_INTERNAL, order.getTotalPrice());
        payment.setPaymentStatus(PaymentStatus.PAYMENT_REFUNDED);

        log.info("[PAYMENT-SERVICE] - 환불 처리 완료: 결제코드={}, 환불금액={}", payment.getCode(), order.getTotalPrice());
        return payment;
    }

    @Override
    @Transactional
    public Payment confirmPayment(PaymentRequest request) {
        throw new UnsupportedOperationException("");
    }

    private boolean processTossPayment(TossPaymentsRequest request) {
        log.info("[PAYMENT-SERVICE] - TOSS API 호출 시작: 주문코드={}, 금액={}", request.orderId(), request.amount());

        try {
            String authorization = "Basic " + Base64.getEncoder()
                    .encodeToString((tossPaymentSecrets + ":").getBytes(StandardCharsets.UTF_8));

            Map<String, Object> requestMap = om.convertValue(request, new TypeReference<>() {
            });

            HttpClient client = HttpClient.newHttpClient();

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(tossPaymentConfirmUrl))
                    .header("Authorization", authorization)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(om.writeValueAsBytes(requestMap)))
                    .build();

            log.info("[PAYMENT-SERVICE] - TOSS API 요청 전송: URL={}", tossPaymentConfirmUrl);
            HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == HttpStatus.OK.value()) {
                log.info("[PAYMENT-SERVICE] - TOSS API 호출 성공: 주문코드={}, 응답코드={}", request.orderId(), response.statusCode());
                return true;
            } else {
                log.error("[PAYMENT-SERVICE] - TOSS API 호출 실패: 주문코드={}, 응답코드={}, 응답본문={}", request.orderId(), response.statusCode(), response.body());
                return false;
            }
        } catch (Exception e) {
            log.error("[PAYMENT-SERVICE] - TOSS API 호출 예외 발생: 주문코드={}, 오류메시지={}", request.orderId(), e.getMessage(), e);
            return false;
        }


    }

}
