package io.eddie.demo.domain.settlements.scheduler;

import io.eddie.demo.domain.settlements.batch.launcher.SettlementJobLauncher;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SettlementJobScheduler {

    private final SettlementJobLauncher jobLauncher;

    @Scheduled(cron = "0 0 9 15 * *")
    public void executeSettlement() throws Exception {
        jobLauncher.run();
    }

}
