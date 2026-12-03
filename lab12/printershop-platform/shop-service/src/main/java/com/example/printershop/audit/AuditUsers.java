package com.example.printershop.audit;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Slf4j
public final class AuditUsers {

    public static final String SYSTEM = "system";

    private AuditUsers() {
    }

    public static String current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                || authentication.getName() == null || authentication.getName().isBlank()) {
            log.debug("Audit no authenticated user in SecurityContext, using '{}'", SYSTEM);
            return SYSTEM;
        }
        return authentication.getName();
    }
}
