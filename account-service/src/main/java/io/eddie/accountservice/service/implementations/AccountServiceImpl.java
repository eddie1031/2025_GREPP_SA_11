package io.eddie.accountservice.service.implementations;

import io.eddie.accountservice.mapper.AuthenticationMapper;
import io.eddie.accountservice.model.dto.CreateAccountRequest;
import io.eddie.accountservice.model.entity.Account;
import io.eddie.accountservice.repository.AccountRepository;
import io.eddie.accountservice.service.AccountService;
import io.eddie.core.events.AccountCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService, UserDetailsService {

    @Value("${accounts.events.topic.name}")
    private String accountEventsTopicName;

    private final PasswordEncoder passwordEncoder;
    private final AccountRepository accountRepository;

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    @Transactional
    public void applyCartCode(String accountCode, String cartCode) {
        log.info("[ACCOUNT-SERVICE] - 장바구니 코드 적용 시작: 계정코드={}, 장바구니코드={}", accountCode, cartCode);
        Account account = getByAccountCode(accountCode);
        account.setCartCode(cartCode);
        log.info("[ACCOUNT-SERVICE] - 장바구니 코드 적용 완료: 계정코드={}", accountCode);
    }

    @Override
    @Transactional
    public void applyDepositCode(String accountCode, String depositCode) {
        log.info("[ACCOUNT-SERVICE] - 예치금 코드 적용 시작: 계정코드={}, 예치금코드={}", accountCode, depositCode);
        Account account = getByAccountCode(accountCode);
        account.setDepositCode(depositCode);
        log.info("[ACCOUNT-SERVICE] - 예치금 코드 적용 완료: 계정코드={}", accountCode);
    }

    @Override
    @Transactional
    public Account create(CreateAccountRequest request) {
        log.info("[ACCOUNT-SERVICE] - 계정 생성 시작: 사용자명={}, 이메일={}", request.username(), request.email());

        Optional<Account> accountOptional = accountRepository.findByEmail(request.email());

        if ( accountOptional.isPresent() ) {
            log.warn("[ACCOUNT-SERVICE] - 계정 생성 실패: 이미 존재하는 이메일={}", request.email());
            throw new IllegalArgumentException("이미 존재하는 회원입니다.");
        }

        Account account = Account.builder()
                .username(request.username())
                .password(passwordEncoder.encode(request.password()))
                .email(request.email())
                .build();

        account = accountRepository.save(account);
        log.info("[ACCOUNT-SERVICE] - 계정 DB 저장 완료: 계정코드={}, 사용자명={}", account.getCode(), account.getUsername());

        AccountCreatedEvent accountCreatedEvent = new AccountCreatedEvent(account.getCode());
        kafkaTemplate.send(accountEventsTopicName, accountCreatedEvent);
        log.info("[ACCOUNT-SERVICE] - 계정 생성 이벤트 발행 완료: 계정코드={}, 토픽={}", account.getCode(), accountEventsTopicName);

        return account;

    }

    @Override
    @Transactional(readOnly = true)
    public Account getByUsername(String username) {
        log.info("[ACCOUNT-SERVICE] - 사용자명으로 계정 조회 시작: 사용자명={}", username);
        Account account = accountRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.error("[ACCOUNT-SERVICE] - 계정 조회 실패: 존재하지 않는 사용자명={}", username);
                    return new IllegalArgumentException("해당 회원은 존재하지 않습니다.");
                });
        log.info("[ACCOUNT-SERVICE] - 사용자명으로 계정 조회 성공: 계정코드={}", account.getCode());
        return account;
    }

    @Override
    @Transactional(readOnly = true)
    public Account getByAccountCode(String accountCode) {
        log.info("[ACCOUNT-SERVICE] - 계정코드로 계정 조회 시작: 계정코드={}", accountCode);
        Account account = accountRepository.findByCode(accountCode)
                .orElseThrow(() -> {
                    log.error("[ACCOUNT-SERVICE] - 계정 조회 실패: 존재하지 않는 계정코드={}", accountCode);
                    return new IllegalArgumentException("해당 회원은 존재하지 않습니다.");
                });
        log.info("[ACCOUNT-SERVICE] - 계정코드로 계정 조회 성공: 사용자명={}", account.getUsername());
        return account;
    }

    @Override
    @Transactional
    public void deleteByCode(String code) {
        log.info("[ACCOUNT-SERVICE] - 계정 삭제 시작: 계정코드={}", code);
        Account findAccount = getByAccountCode(code);
        accountRepository.delete(findAccount);
        log.info("[ACCOUNT-SERVICE] - 계정 삭제 완료: 계정코드={}, 사용자명={}", code, findAccount.getUsername());
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        Account account = getByUsername(username);

        return AuthenticationMapper.toDetails(account);
    }

}
