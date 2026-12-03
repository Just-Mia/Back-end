package com.example.printershop.quartz;

import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.Trigger;
import org.quartz.impl.JobExecutionContextImpl;
import org.quartz.spi.OperableTrigger;
import org.quartz.spi.TriggerFiredBundle;

import java.util.Date;



final class QuartzTestSupport {
    private QuartzTestSupport() {

    }

    static JobExecutionContext context(JobDetail detail, Trigger trigger) {

        TriggerFiredBundle bundle = new TriggerFiredBundle(detail, (OperableTrigger) trigger, null, false,
                new Date(), new Date(), null, null);
        return new JobExecutionContextImpl(null, bundle, null);

    }

    static JobDataMap merged(JobDetail detail, Trigger trigger) {
        return context(detail, trigger).getMergedJobDataMap();

    }
}
