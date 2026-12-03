package com.example.printershop.job;

import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;

import java.util.Set;
import java.util.TreeSet;


public final class JobParams {
    private final String jobName;
    private final JobDataMap data;

    private JobParams(String jobName, JobDataMap data) {
        this.jobName = jobName;
        this.data = data;
    }

    public static JobParams from(JobExecutionContext context, Set<String> knownKeys) {
        JobDataMap merged = context.getMergedJobDataMap();
        String jobName = context.getJobDetail().getKey().toString();
        for (String key : merged.getKeys()) {
            if (!knownKeys.contains(key)) {

                throw new JobParameterException("Unknown JobDataMap key '" + key + "' for job " + jobName
                        + "; allowed keys: " + String.join(", ", new TreeSet<>(knownKeys)));
            }
        }
        return new JobParams(jobName, merged);
    }

    public int requireInt(String key) {
        Object value = require(key);
        if (value instanceof Integer || value instanceof Short || value instanceof Byte) {
            return ((Number) value).intValue();
        }
        if (value instanceof Long l) {
            return Math.toIntExact(l);
        }
        if (value instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException e) {
                throw invalid(key, value, "an integer");
            }
        }
        throw invalid(key, value, "an integer");
    }

    public String requireString(String key) {
        Object value = require(key);
        if (value instanceof String s && !s.isBlank()) {
            return s;
        }
        throw invalid(key, value, "a non-blank string");
    }

    private Object require(String key) {
        if (!data.containsKey(key) || data.get(key) == null) {
            throw new JobParameterException("Missing JobDataMap key '" + key + "' for job " + jobName);
        }
        return data.get(key);
    }



    private JobParameterException invalid(String key, Object value, String expected) {
        return new JobParameterException("JobDataMap key '" + key + "' of job " + jobName
                + " must be " + expected + ", but was " + value + " (" + value.getClass().getSimpleName() + ")");
    }
}
