package io.eddie.accountservice.api;

import io.eddie.accountservice.mapper.AccountMapper;
import io.eddie.accountservice.model.dto.AccountDescription;
import io.eddie.accountservice.model.dto.AccountDetail;
import io.eddie.accountservice.model.dto.CreateAccountRequest;
import io.eddie.accountservice.service.AccountService;
import io.eddie.core.model.web.BaseResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/accounts")
public class AccountApiController {

    private final AccountService accountService;

    public AccountApiController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<AccountDescription> createAccount(
            @RequestBody @Valid CreateAccountRequest request
    ) {
        log.info("[ACCOUNT] - 회원가입 요청 수신: 사용자명={}", request.username());
        AccountDescription result = AccountMapper.toDescription(accountService.create(request));
        log.info("[ACCOUNT] - 회원가입 완료: 계정코드={}, 사용자명={}", result.accountCode(), request.username());
        return new BaseResponse<>(
                result,
                "성공적으로 회원가입이 되었습니다."
        );
    }

    @GetMapping("/{code}")
    public BaseResponse<AccountDetail> getAccountDetail(
            @PathVariable String code
    ) {
        log.info("[ACCOUNT] - 회원 정보 조회 요청 수신: 계정코드={}", code);
        AccountDetail result = AccountMapper.toDetail(accountService.getByAccountCode(code));
        log.info("[ACCOUNT] - 회원 정보 조회 성공: 계정코드={}, 사용자명={}", code, result.username());
        return new BaseResponse<>(
                result,
                "회원 정보를 성공적으로 불러왔습니다.");
    }


}
