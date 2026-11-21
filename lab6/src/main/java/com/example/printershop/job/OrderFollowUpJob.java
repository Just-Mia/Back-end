package com.example.printershop.job;

import com.example.printershop.service.OrderFollowUpService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;

import java.util.Set;


@Slf4j
@DisallowConcurrentExecution
@RequiredArgsConstructor

public class OrderFollowUpJob extends AbstractParameterizedJob {

    public static final String BATCH_SIZE = "batchSize";
    public static final String MIN_AGE_MINUTES = "minAgeMinutes";
    public static final String MAX_ATTEMPTS = "maxAttempts";

    private final OrderFollowUpService orderFollowUpService;

    @Override
    protected Set<String> knownKeys() {
        return Set.of(BATCH_SIZE, MIN_AGE_MINUTES, MAX_ATTEMPTS);
    }

    @Override
    protected void run(JobParams params) {

        int batchSize = params.requireInt(BATCH_SIZE);
        int minAgeMinutes = params.requireInt(MIN_AGE_MINUTES);
        int maxAttempts = params.requireInt(MAX_ATTEMPTS);
        int sent = orderFollowUpService.sendFollowUps(batchSize, minAgeMinutes, maxAttempts);
        log.info("[Quartz] OrderFollowUpJob: sent {} e-mail(s) (batchSize={}, minAgeMinutes={}, maxAttempts={})",
                sent, batchSize, minAgeMinutes, maxAttempts);
    }
}
