package io.eddie.demo.domain.payments.api;

import io.eddie.core.model.web.BaseResponse;
import io.eddie.demo.domain.payments.mapper.PaymentMapper;
import io.eddie.demo.domain.payments.model.dto.PaymentRequest;
import io.eddie.demo.domain.payments.model.entity.Payment;
import io.eddie.demo.domain.payments.model.vo.DepositPaymentRequest;
import io.eddie.demo.domain.payments.model.vo.PaymentConfirmRequest;
import io.eddie.demo.domain.payments.model.vo.PaymentDescription;
import io.eddie.demo.domain.payments.model.vo.PaymentType;
import io.eddie.demo.domain.payments.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;


@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/payments")
public class PaymentApiController {

    private final PaymentService paymentService;

    @PostMapping("/process")
    public BaseResponse<PaymentDescription> processPayment(
            @RequestHeader("X-CODE") String accountCode,
            @RequestBody @Valid PaymentConfirmRequest request
    ) {
        log.info("[PAYMENT] - 결제 처리 요청 수신: 계정코드={}, 주문코드={}, 결제금액={}", accountCode, request.orderCode(), request.amount());
        Payment payment = paymentService.process(accountCode, request);
        log.info("[PAYMENT] - 결제 처리 완료: 결제코드={}, 결제상태={}", payment.getCode(), payment.getPaymentStatus());
        return new BaseResponse<>(
                PaymentMapper.toDescription(payment),
                "결제를 성공적으로 처리하였습니다."
        );

    }

    @PostMapping("/toss")
    public BaseResponse<PaymentDescription> tossPayment(
            @RequestHeader("X-CODE") String accountCode,
            @RequestBody @Valid PaymentConfirmRequest request
    ) {
        log.info("[PAYMENT] - TOSS 결제 요청 수신: 계정코드={}, 주문코드={}, 결제키={}", accountCode, request.orderCode(), request.paymentKey());
        Payment payment = paymentService.pay(
                new PaymentRequest(accountCode, PaymentType.TOSS_PAYMENT, request.paymentKey(), request.orderCode(), request.amount())
        );
        log.info("[PAYMENT] - TOSS 결제 완료: 결제코드={}, 결제상태={}, 결제금액={}", payment.getCode(), payment.getPaymentStatus(), payment.getAmount());
        return new BaseResponse<>(
                PaymentMapper.toDescription(payment),
                "결제를 성공적으로 처리하였습니다."
        );
    }

    @PostMapping("/deposit")
    public BaseResponse<PaymentDescription> depositPayment(
            @RequestHeader("X-CODE") String accountCode,
            @RequestBody @Valid DepositPaymentRequest request
    ) {
        log.info("[PAYMENT] - 예치금 결제 요청 수신: 계정코드={}, 주문코드={}, 결제금액={}", accountCode, request.orderCode(), request.amount());
        Payment payment = paymentService.pay(
                new PaymentRequest(accountCode, PaymentType.DEPOSIT, null, request.orderCode(), request.amount())
        );
        log.info("[PAYMENT] - 예치금 결제 완료: 결제코드={}, 결제상태={}, 결제금액={}", payment.getCode(), payment.getPaymentStatus(), payment.getAmount());
        return new BaseResponse<>(
                PaymentMapper.toDescription(payment),
                "결제를 성공적으로 처리하였습니다."
        );

    }


}
