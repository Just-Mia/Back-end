package com.example.printershop.quartz;

import com.example.printershop.configuration.QuartzConfig;
import com.example.printershop.job.DailyOrderReportJob;
import com.example.printershop.job.OrderFollowUpJob;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.quartz.CronExpression;
import org.quartz.CronTrigger;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.SimpleTrigger;
import org.quartz.Trigger;

import java.util.List;
import java.util.TimeZone;

import static org.assertj.core.api.Assertions.assertThat;


class QuartzConfigTest {

    private final QuartzConfig config = new QuartzConfig();

    private List<Trigger> allTriggers() {
        return List.of(config.orderFollowUpFrequentTrigger(), config.orderFollowUpNightlyTrigger(),
                config.dailyOrderReportTrigger());
    }

    @Test
    @DisplayName("завдання та тригери мають чітко визначені name і group, а кожен тригер вказує на своє завдання через JobKey")
    void jobsAndTriggersHaveNamesGroupsAndJobKeys() {
        JobDetail followUp = config.orderFollowUpJobDetail();
        JobDetail report = config.dailyOrderReportJobDetail();

        assertThat(followUp.getKey()).isEqualTo(QuartzConfig.ORDER_FOLLOW_UP_JOB);
        assertThat(followUp.getKey().getName()).isEqualTo("orderFollowUpJob");
        assertThat(report.getKey()).isEqualTo(QuartzConfig.DAILY_REPORT_JOB);
        assertThat(report.getKey().getGroup()).isEqualTo("printershop");
        assertThat(followUp.getJobClass()).isEqualTo(OrderFollowUpJob.class);
        assertThat(report.getJobClass()).isEqualTo(DailyOrderReportJob.class);

        assertThat(config.orderFollowUpFrequentTrigger().getJobKey()).isEqualTo(QuartzConfig.ORDER_FOLLOW_UP_JOB);
        assertThat(config.orderFollowUpNightlyTrigger().getJobKey()).isEqualTo(QuartzConfig.ORDER_FOLLOW_UP_JOB);
        assertThat(config.dailyOrderReportTrigger().getJobKey()).isEqualTo(QuartzConfig.DAILY_REPORT_JOB);

        assertThat(allTriggers()).allSatisfy(t -> {
            assertThat(t.getKey().getName()).isNotBlank();
            assertThat(t.getKey().getGroup()).isEqualTo(QuartzConfig.GROUP);
        });
        assertThat(allTriggers()).extracting(Trigger::getKey).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("одне завдання має два тригери")
    void followUpJobHasTwoTriggers() {
        long forFollowUp = allTriggers().stream()
                .filter(t -> t.getJobKey().equals(QuartzConfig.ORDER_FOLLOW_UP_JOB)).count();

        assertThat(forFollowUp).isEqualTo(2);
    }

    @Test
    @DisplayName("завдання durable (потрібно для реєстрації без тригера) і повторюються після аварії вузла")
    void jobsAreDurableAndRequestRecovery() {
        for (JobDetail detail : List.of(config.orderFollowUpJobDetail(), config.dailyOrderReportJobDetail())) {
            assertThat(detail.isDurable()).isTrue();
            assertThat(detail.requestsRecovery()).isTrue();
        }
    }

    @Test
    @DisplayName("паралельний запуск заборонено для обох завдань")
    void concurrentExecutionIsDisallowed() {
        assertThat(config.orderFollowUpJobDetail().isConcurrentExecutionDisallowed()).isTrue();
        assertThat(config.dailyOrderReportJobDetail().isConcurrentExecutionDisallowed()).isTrue();
        assertThat(OrderFollowUpJob.class.isAnnotationPresent(DisallowConcurrentExecution.class)).isTrue();
        assertThat(DailyOrderReportJob.class.isAnnotationPresent(DisallowConcurrentExecution.class)).isTrue();
    }






    @Test
    @DisplayName("значення тригера мають пріоритет, а ключі, яких у тригері немає, зберігають значення завдання")
    void triggerValuesWinAndOtherKeysKeepJobDefaults() {
        JobDetail detail = config.orderFollowUpJobDetail();

        JobDataMap frequent = QuartzTestSupport.merged(detail, config.orderFollowUpFrequentTrigger());
        assertThat(frequent.getInt(OrderFollowUpJob.BATCH_SIZE)).isEqualTo(5);
        assertThat(frequent.getInt(OrderFollowUpJob.MIN_AGE_MINUTES)).isEqualTo(60);
        assertThat(frequent.getInt(OrderFollowUpJob.MAX_ATTEMPTS)).isEqualTo(3);

        JobDataMap nightly = QuartzTestSupport.merged(detail, config.orderFollowUpNightlyTrigger());
        assertThat(nightly.getInt(OrderFollowUpJob.BATCH_SIZE)).isEqualTo(100);
        assertThat(nightly.getInt(OrderFollowUpJob.MAX_ATTEMPTS)).isEqualTo(5);
        assertThat(nightly.getInt(OrderFollowUpJob.MIN_AGE_MINUTES)).isEqualTo(60);


        assertThat(detail.getJobDataMap().getInt(OrderFollowUpJob.BATCH_SIZE)).isEqualTo(10);
    }

    @Test
    @DisplayName("тригер звіту нічого не перевизначає - діють значення завдання")
    void reportTriggerInheritsEverything() {
        JobDataMap data = QuartzTestSupport.merged(config.dailyOrderReportJobDetail(), config.dailyOrderReportTrigger());

        assertThat(data.getInt(DailyOrderReportJob.DAYS_BACK)).isEqualTo(1);
        assertThat(data.getString(DailyOrderReportJob.ZONE)).isEqualTo("Europe/Kyiv");
    }



    @Test
    @DisplayName("кожен тригер має явну misfire-інструкцію (а не типову SMART_POLICY)")
    void everyTriggerHasAnExplicitMisfireInstruction() {
        SimpleTrigger frequent = (SimpleTrigger) config.orderFollowUpFrequentTrigger();
        CronTrigger nightly = (CronTrigger) config.orderFollowUpNightlyTrigger();
        CronTrigger report = (CronTrigger) config.dailyOrderReportTrigger();

        assertThat(frequent.getMisfireInstruction())
                .isEqualTo(SimpleTrigger.MISFIRE_INSTRUCTION_RESCHEDULE_NEXT_WITH_REMAINING_COUNT);
        assertThat(nightly.getMisfireInstruction()).isEqualTo(CronTrigger.MISFIRE_INSTRUCTION_DO_NOTHING);
        assertThat(report.getMisfireInstruction()).isEqualTo(CronTrigger.MISFIRE_INSTRUCTION_FIRE_ONCE_NOW);

        assertThat(allTriggers()).allSatisfy(t ->
                assertThat(t.getMisfireInstruction()).isNotEqualTo(Trigger.MISFIRE_INSTRUCTION_SMART_POLICY));
    }

    @Test
    @DisplayName("частий тригер: кожні 60 с без кінця")
    void frequentTriggerRepeatsEveryMinuteForever() {
        SimpleTrigger trigger = (SimpleTrigger) config.orderFollowUpFrequentTrigger();

        assertThat(trigger.getRepeatInterval()).isEqualTo(60_000L);
        assertThat(trigger.getRepeatCount()).isEqualTo(SimpleTrigger.REPEAT_INDEFINITELY);
    }



    @Test
    @DisplayName("cron-тригери мають явний часовий пояс, а не пояс сервера й не GMT")
    void cronTriggersHaveAnExplicitTimeZone() {
        for (Trigger trigger : List.of(config.orderFollowUpNightlyTrigger(), config.dailyOrderReportTrigger())) {
            CronTrigger cron = (CronTrigger) trigger;
            assertThat(CronExpression.isValidExpression(cron.getCronExpression())).isTrue();
            assertThat(cron.getTimeZone().getID()).isEqualTo(QuartzConfig.ZONE_ID).isNotEqualTo("GMT");
        }
        assertThat(((CronTrigger) config.orderFollowUpNightlyTrigger()).getCronExpression()).isEqualTo("0 0 3 * * ?");
        assertThat(((CronTrigger) config.dailyOrderReportTrigger()).getCronExpression()).isEqualTo("0 10 0 * * ?");
    }

    @Test
    @DisplayName("демонстрація: невідомий id зони мовчки перетворюється на GMT, тому тест перевіряє id")
    void unknownZoneIdSilentlyBecomesGmt() {
        assertThat(TimeZone.getTimeZone("Europe/Nowhere").getID()).isEqualTo("GMT");
        assertThat(TimeZone.getTimeZone(QuartzConfig.ZONE_ID).getID()).isEqualTo("Europe/Kyiv");
    }
}
