package com.example.printershop.configuration;

import com.example.printershop.job.DailyOrderReportJob;
import com.example.printershop.job.OrderFollowUpJob;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.TriggerKey;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.TimeZone;


@Configuration
public class QuartzConfig {

    public static final String GROUP = "printershop";


    public static final JobKey ORDER_FOLLOW_UP_JOB = JobKey.jobKey("orderFollowUpJob", GROUP);
    public static final JobKey DAILY_REPORT_JOB = JobKey.jobKey("dailyOrderReportJob", GROUP);

    public static final TriggerKey FOLLOW_UP_FREQUENT_TRIGGER = TriggerKey.triggerKey("orderFollowUpFrequentTrigger", GROUP);
    public static final TriggerKey FOLLOW_UP_NIGHTLY_TRIGGER = TriggerKey.triggerKey("orderFollowUpNightlyTrigger", GROUP);
    public static final TriggerKey DAILY_REPORT_TRIGGER = TriggerKey.triggerKey("dailyOrderReportTrigger", GROUP);


    public static final String ZONE_ID = "Europe/Kyiv";
    private static final TimeZone ZONE = TimeZone.getTimeZone(ZONE_ID);



    @Bean

    public JobDetail orderFollowUpJobDetail() {
        return JobBuilder.newJob(OrderFollowUpJob.class)
                .withIdentity(ORDER_FOLLOW_UP_JOB)
                .withDescription("Sends a follow-up e-mail for orders older than minAgeMinutes (once per order)")
                .usingJobData(OrderFollowUpJob.BATCH_SIZE, 10)
                .usingJobData(OrderFollowUpJob.MIN_AGE_MINUTES, 60)
                .usingJobData(OrderFollowUpJob.MAX_ATTEMPTS, 3)
                .storeDurably()
                .requestRecovery(true)
                .build();
    }


    @Bean

    public Trigger orderFollowUpFrequentTrigger() {
        return TriggerBuilder.newTrigger()
                .forJob(ORDER_FOLLOW_UP_JOB)
                .withIdentity(FOLLOW_UP_FREQUENT_TRIGGER)
                .usingJobData(OrderFollowUpJob.BATCH_SIZE, 5)
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInSeconds(60)
                        .repeatForever()

                        .withMisfireHandlingInstructionNextWithRemainingCount())
                .build();
    }


    @Bean
    public Trigger orderFollowUpNightlyTrigger() {
        return TriggerBuilder.newTrigger()
                .forJob(ORDER_FOLLOW_UP_JOB)
                .withIdentity(FOLLOW_UP_NIGHTLY_TRIGGER)
                .usingJobData(OrderFollowUpJob.BATCH_SIZE, 100)
                .usingJobData(OrderFollowUpJob.MAX_ATTEMPTS, 5)
                .withSchedule(CronScheduleBuilder.cronSchedule("0 0 3 * * ?")
                        .inTimeZone(ZONE)

                        .withMisfireHandlingInstructionDoNothing())
                .build();
    }



    @Bean
    public JobDetail dailyOrderReportJobDetail() {
        return JobBuilder.newJob(DailyOrderReportJob.class)
                .withIdentity(DAILY_REPORT_JOB)
                .withDescription("Stores the number of orders and items for one calendar day")
                .usingJobData(DailyOrderReportJob.DAYS_BACK, 1)
                .usingJobData(DailyOrderReportJob.ZONE, ZONE_ID)
                .storeDurably()
                .requestRecovery(true)
                .build();
    }

    @Bean

    public Trigger dailyOrderReportTrigger() {
        return TriggerBuilder.newTrigger()
                .forJob(DAILY_REPORT_JOB)
                .withIdentity(DAILY_REPORT_TRIGGER)
                .withSchedule(CronScheduleBuilder.cronSchedule("0 10 0 * * ?")
                        .inTimeZone(ZONE)
                        .withMisfireHandlingInstructionFireAndProceed())
                .build();
    }
}
