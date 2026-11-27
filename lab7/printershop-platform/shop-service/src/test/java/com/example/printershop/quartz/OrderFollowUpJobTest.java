package com.example.printershop.quartz;

import com.example.printershop.configuration.QuartzConfig;
import com.example.printershop.job.JobParameterException;
import com.example.printershop.job.JobParams;
import com.example.printershop.job.OrderFollowUpJob;
import com.example.printershop.service.OrderFollowUpService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class OrderFollowUpJobTest {

    @Mock
    private OrderFollowUpService service;

    private final QuartzConfig config = new QuartzConfig();


    @Test
    @DisplayName("завдання легке: читає параметри й робить один виклик сервісу (значення нічного тригера мають пріоритет)")
    void readsParametersAndMakesOneServiceCall() throws Exception {
        JobExecutionContext context = QuartzTestSupport.context(
                config.orderFollowUpJobDetail(), config.orderFollowUpNightlyTrigger());

        new OrderFollowUpJob(service).execute(context);

        verify(service).sendFollowUps(100, 60, 5);
        verifyNoMoreInteractions(service);
    }


    @Test
    @DisplayName("частий тригер: batchSize з тригера, решта - значення завдання")
    void frequentTriggerUsesItsOwnBatchSize() throws Exception {
        JobExecutionContext context = QuartzTestSupport.context(
                config.orderFollowUpJobDetail(), config.orderFollowUpFrequentTrigger());

        new OrderFollowUpJob(service).execute(context);

        verify(service).sendFollowUps(5, 60, 3);
    }


    @Test

    @DisplayName("ключ із помилкою в назві: явна помилка, сервіс не викликається, безпечних 'тихих' значень за замовчуванням немає")
    void misspelledKeyFailsExplicitly() {
        Trigger typo = TriggerBuilder.newTrigger().forJob(QuartzConfig.ORDER_FOLLOW_UP_JOB)
                .usingJobData("batchSze", 3).build();
        JobExecutionContext context = QuartzTestSupport.context(config.orderFollowUpJobDetail(), typo);

        assertThatThrownBy(() -> JobParams.from(context, Set.of("batchSize", "minAgeMinutes", "maxAttempts")))
                .isInstanceOf(JobParameterException.class)
                .hasMessageContaining("Unknown JobDataMap key 'batchSze'");

        assertThatThrownBy(() -> new OrderFollowUpJob(service).execute(context))
                .isInstanceOf(JobExecutionException.class)
                .hasCauseInstanceOf(JobParameterException.class);
        verifyNoInteractions(service);
    }


    @Test
    @DisplayName("відсутній ключ: явна помилка з назвою ключа")
    void missingKeyFailsExplicitly() {
        JobDetail withoutDefaults = JobBuilder.newJob(OrderFollowUpJob.class)
                .withIdentity(QuartzConfig.ORDER_FOLLOW_UP_JOB)
                .usingJobData("batchSize", 5)
                .storeDurably().build();
        Trigger trigger = TriggerBuilder.newTrigger().forJob(withoutDefaults).build();
        JobExecutionContext context = QuartzTestSupport.context(withoutDefaults, trigger);

        assertThatThrownBy(() -> new OrderFollowUpJob(service).execute(context))
                .isInstanceOf(JobExecutionException.class)
                .hasRootCauseInstanceOf(JobParameterException.class)
                .hasRootCauseMessage("Missing JobDataMap key 'minAgeMinutes' for job printershop.orderFollowUpJob");
        verifyNoInteractions(service);
    }


    @Test
    @DisplayName("ключ невірного типу: явна помилка")

    void wrongTypeFailsExplicitly() {
        Trigger bad = TriggerBuilder.newTrigger().forJob(QuartzConfig.ORDER_FOLLOW_UP_JOB)
                .usingJobData("batchSize", "many").build();
        JobExecutionContext context = QuartzTestSupport.context(config.orderFollowUpJobDetail(), bad);

        assertThatThrownBy(() -> new OrderFollowUpJob(service).execute(context))
                .isInstanceOf(JobExecutionException.class)
                .hasRootCauseMessage("JobDataMap key 'batchSize' of job printershop.orderFollowUpJob must be an integer, "
                        + "but was many (String)");
    }

    @Test
    @DisplayName("збій компонента фіксується (JobExecutionException) без негайного повтору; сервіс викликано рівно один раз")
    void failureIsRecordedAndNotRefiredImmediately() {
        doThrow(new IllegalStateException("database is down")).when(service).sendFollowUps(anyInt(), anyLong(), anyInt());
        JobExecutionContext context = QuartzTestSupport.context(
                config.orderFollowUpJobDetail(), config.orderFollowUpFrequentTrigger());

        assertThatThrownBy(() -> new OrderFollowUpJob(service).execute(context))
                .isInstanceOfSatisfying(JobExecutionException.class, e -> {
                    assertThat(e.refireImmediately()).isFalse();        // нескінченного циклу повторів немає
                    assertThat(e.unscheduleFiringTrigger()).isFalse();  // тригер лишається, наступний запуск - за розкладом
                    assertThat(e).hasCauseInstanceOf(IllegalStateException.class);
                });
        verify(service, times(1)).sendFollowUps(5, 60L, 3);
    }
}
