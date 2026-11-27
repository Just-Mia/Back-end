package com.example.printershop.quartz;

import com.example.printershop.configuration.QuartzConfig;
import com.example.printershop.job.DailyOrderReportJob;
import com.example.printershop.service.DailyOrderReportService;
import com.example.printershop.service.DailyOrderReportService.ReportResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)

class DailyOrderReportJobTest {

    @Mock

    private DailyOrderReportService service;

    private final QuartzConfig config = new QuartzConfig();


    @Test
    @DisplayName("передає в сервіс значення завдання за замовчуванням")
    void usesJobDefaults() throws Exception {
        when(service.generate(anyInt(), anyString()))
                .thenReturn(new ReportResult(LocalDate.of(2026, 10, 20), 3, 7, true));
        JobExecutionContext context = QuartzTestSupport.context(
                config.dailyOrderReportJobDetail(), config.dailyOrderReportTrigger());

        new DailyOrderReportJob(service).execute(context);

        verify(service).generate(1, "Europe/Kyiv");
    }


    @Test
    @DisplayName("значення тригера перевизначає daysBack, а zone лишається зі значення завдання")

    void triggerOverridesOneKey() throws Exception {
        Trigger today = TriggerBuilder.newTrigger().forJob(QuartzConfig.DAILY_REPORT_JOB)
                .usingJobData(DailyOrderReportJob.DAYS_BACK, 0).build();
        when(service.generate(anyInt(), anyString()))
                .thenReturn(new ReportResult(LocalDate.of(2026, 10, 21), 1, 1, true));

        new DailyOrderReportJob(service).execute(QuartzTestSupport.context(config.dailyOrderReportJobDetail(), today));

        verify(service).generate(0, "Europe/Kyiv");
    }

    @Test

    @DisplayName("помилка в назві ключа - явна помилка")

    void misspelledKeyFailsExplicitly() {

        Trigger typo = TriggerBuilder.newTrigger().forJob(QuartzConfig.DAILY_REPORT_JOB)
                .usingJobData("daysBak", 0).build();
        JobExecutionContext context = QuartzTestSupport.context(config.dailyOrderReportJobDetail(), typo);

        assertThatThrownBy(() -> new DailyOrderReportJob(service).execute(context))
                .isInstanceOf(JobExecutionException.class)
                .hasRootCauseMessage("Unknown JobDataMap key 'daysBak' for job printershop.dailyOrderReportJob; "
                        + "allowed keys: [daysBack, zone]");
    }

    @Test
    @DisplayName("збій сервісу фіксується без негайного повтору")

    void failureIsNotRefiredImmediately() {
        when(service.generate(anyInt(), anyString())).thenThrow(new IllegalStateException("db down"));
        JobExecutionContext context = QuartzTestSupport.context(
                config.dailyOrderReportJobDetail(), config.dailyOrderReportTrigger());

        assertThatThrownBy(() -> new DailyOrderReportJob(service).execute(context))
                .isInstanceOfSatisfying(JobExecutionException.class,
                        e -> assertThat(e.refireImmediately()).isFalse());
    }
}
