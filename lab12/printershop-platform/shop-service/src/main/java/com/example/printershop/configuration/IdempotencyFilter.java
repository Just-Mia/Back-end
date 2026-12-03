package com.example.printershop.configuration;

import com.example.printershop.domain.model.IdempotencyRecord;
import com.example.printershop.repository.IdempotencyRecordRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Optional;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
public class IdempotencyFilter extends OncePerRequestFilter {
    public static final String HEADER = "Idempotency-Key";
    private static final String ORDERS_PATH = "/api/orders";
    private static final String IN_PROGRESS_BODY =
            "{\"message\":\"A request with this Idempotency-Key is still being processed\"}";

    private final IdempotencyRecordRepository repository;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.POST.matches(request.getMethod())
                || !ORDERS_PATH.equals(request.getRequestURI())
                || !StringUtils.hasText(request.getHeader(HEADER));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            chain.doFilter(request, response);
            return;
        }
        String username = authentication.getName();
        String key = request.getHeader(HEADER).trim();

        Optional<IdempotencyRecord> existing = repository.findByUsernameAndIdempotencyKey(username, key);
        if (existing.isPresent()) {
            replay(existing.get(), response);
            return;
        }

        IdempotencyRecord record;
        try {
            record = repository.saveAndFlush(new IdempotencyRecord(username, key, OffsetDateTime.now()));
        } catch (DataIntegrityViolationException e) {
            Optional<IdempotencyRecord> concurrent = repository.findByUsernameAndIdempotencyKey(username, key);
            if (concurrent.isPresent()) {
                replay(concurrent.get(), response);
            } else {
                writeConflict(response);
            }
            return;
        }

        ContentCachingResponseWrapper wrapped = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(request, wrapped);
        } catch (Throwable ex) {
            repository.deleteById(record.getId());
            throw ex;
        }

        if (wrapped.getStatus() >= HttpStatus.INTERNAL_SERVER_ERROR.value()) {
            repository.deleteById(record.getId());
        } else {
            record.setStatusCode(wrapped.getStatus());
            record.setContentType(wrapped.getContentType());
            record.setResponseBody(new String(wrapped.getContentAsByteArray(), StandardCharsets.UTF_8));
            repository.save(record);
        }
        wrapped.copyBodyToResponse();
    }

    private void replay(IdempotencyRecord record, HttpServletResponse response) throws IOException {
        if (record.getStatusCode() == null) {
            writeConflict(response);
            return;
        }
        response.setStatus(record.getStatusCode());
        if (record.getContentType() != null) {
            response.setContentType(record.getContentType());
        }
        if (record.getResponseBody() != null) {
            response.getOutputStream().write(record.getResponseBody().getBytes(StandardCharsets.UTF_8));
        }
    }

    private void writeConflict(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.CONFLICT.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getOutputStream().write(IN_PROGRESS_BODY.getBytes(StandardCharsets.UTF_8));
    }
}
