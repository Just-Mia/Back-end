package com.example.printershop.importer;

import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

public class ImportIdentityListener implements JobExecutionListener {

    private final String identity;

    public ImportIdentityListener(String identity) {
        this.identity = identity;
    }

    @Override
    public void beforeJob(JobExecution jobExecution) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                identity, null, List.of(new SimpleGrantedAuthority("ROLE_IMPORT"))));
        SecurityContextHolder.setContext(context);
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        SecurityContextHolder.clearContext();
    }
}
