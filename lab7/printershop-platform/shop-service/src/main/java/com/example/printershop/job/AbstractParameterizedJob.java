package com.example.printershop.job;

import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

import java.util.Set;



@Slf4j

public abstract class AbstractParameterizedJob implements Job {


    protected abstract Set<String> knownKeys();

    protected abstract void run(JobParams params);

    @Override
    public final void execute(JobExecutionContext context) throws JobExecutionException {
        String name = getClass().getSimpleName();
        try {
            run(JobParams.from(context, knownKeys()));
        } catch (RuntimeException e) {
            log.error("[Quartz] {} failed - error recorded, no immediate retry; the next scheduled firing tries again",
                    name, e);
            throw new JobExecutionException(name + " failed: " + e.getMessage(), e);
        }
    }
}
