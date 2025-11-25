package io.eddie.accountservice.service.handler;

import io.eddie.accountservice.service.AccountService;
import io.eddie.core.commands.NotifyAccountCreateFailedAlertCommand;
import io.eddie.core.commands.NotifyCreatedAccountAlertCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@KafkaListener(topics = {
        "${accounts.commands.topic.name}"
})
@RequiredArgsConstructor
public class AccountCommandHandler {

    private final AccountService accountService;

    @KafkaHandler
    public void handleCommand(@Payload NotifyCreatedAccountAlertCommand command) {

        String target = command.accountCode();

        log.info("@@ 새로운 계정이 생성되었습니다 : {}", target);

    }

    @KafkaHandler
    public void handleCommand(@Payload NotifyAccountCreateFailedAlertCommand command) {

        accountService.deleteByCode(command.accountCode());

        String target = command.accountCode();

        log.info("@@ 계정 생성에 실패하였습니다. : {}", target);

    }


}
