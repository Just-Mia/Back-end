package com.example.printershop.importer;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

@Service
public class ProductImportService {

    private final JobOperator jobOperator;
    private final Job productImportJob;
    private final JobRepository jobRepository;
    private final ImportFileResolver fileResolver;

    public ProductImportService(@Qualifier("importJobOperator") JobOperator jobOperator,
                                Job productImportJob,
                                JobRepository jobRepository,
                                ImportFileResolver fileResolver) {
        this.jobOperator = jobOperator;
        this.productImportJob = productImportJob;
        this.jobRepository = jobRepository;
        this.fileResolver = fileResolver;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public long start(String fileName, boolean force, String requestedBy) {
        Path file = fileResolver.resolve(fileName);
        String checksum;
        try {
            checksum = fileResolver.checksum(file);
        } catch (IOException e) {
            throw new ImportException(HttpStatus.INTERNAL_SERVER_ERROR, "Cannot read file: " + fileName);
        }

        JobParametersBuilder parameters = new JobParametersBuilder()
                .addString("file", fileName)
                .addString("checksum", checksum)
                .addString("path", file.toString(), false)
                .addString("requestedBy", requestedBy, false);
        if (force) {
            parameters.addLong("runId", System.currentTimeMillis());
        }

        try {
            JobExecution execution = jobOperator.start(productImportJob, parameters.toJobParameters());
            return execution.getId();
        } catch (Exception e) {
            if (e instanceof JobInstanceAlreadyCompleteException || e instanceof JobExecutionAlreadyRunningException) {
                throw new ImportException(HttpStatus.CONFLICT,
                        "This file has already been imported or is being imported. Use force=true to run it again");
            }
            throw new ImportException(HttpStatus.INTERNAL_SERVER_ERROR, "Import cannot be started: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    public ImportStatus status(long executionId) {
        JobExecution execution = jobRepository.getJobExecution(executionId);
        if (execution == null) {
            throw new ImportException(HttpStatus.NOT_FOUND, "Import execution not found: " + executionId);
        }
        long read = 0;
        long write = 0;
        long filter = 0;
        long skip = 0;
        long readSkip = 0;
        long processSkip = 0;
        long writeSkip = 0;
        for (StepExecution step : execution.getStepExecutions()) {
            read += step.getReadCount();
            write += step.getWriteCount();
            filter += step.getFilterCount();
            skip += step.getSkipCount();
            readSkip += step.getReadSkipCount();
            processSkip += step.getProcessSkipCount();
            writeSkip += step.getWriteSkipCount();
        }
        return new ImportStatus(execution.getId(), execution.getStatus().name(),
                execution.getExitStatus().getExitCode(),
                Objects.toString(execution.getStartTime(), null),
                Objects.toString(execution.getEndTime(), null),
                read, write, filter, skip, readSkip, processSkip, writeSkip);
    }
}
