package com.example.printershop.job;

import com.example.printershop.service.DailyOrderReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;

import java.util.Set;


@Slf4j
@DisallowConcurrentExecution
@RequiredArgsConstructor

public class DailyOrderReportJob extends AbstractParameterizedJob {

    public static final String DAYS_BACK = "daysBack";
    public static final String ZONE = "zone";

    private final DailyOrderReportService dailyOrderReportService;

    @Override
    protected Set<String> knownKeys() {
        return Set.of(DAYS_BACK, ZONE);
    }

    @Override
    protected void run(JobParams params) {
        int daysBack = params.requireInt(DAYS_BACK);
        String zone = params.requireString(ZONE);
        DailyOrderReportService.ReportResult result = dailyOrderReportService.generate(daysBack, zone);
        log.info("[Quartz] DailyOrderReportJob: {} -> {} order(s), {} item(s), changed={}",
                result.date(), result.ordersCount(), result.itemsCount(), result.changed());
    }
}
