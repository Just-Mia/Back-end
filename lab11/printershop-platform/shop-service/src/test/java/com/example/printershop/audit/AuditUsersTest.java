package com.example.printershop.audit;

import com.example.printershop.importer.ImportIdentityListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuditUsersTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Без користувача в SecurityContext автором є system")
    void missingUserFallsBackToSystem() {
        SecurityContextHolder.clearContext();

        assertThat(AuditUsers.current()).isEqualTo(AuditUsers.SYSTEM);
    }

    @Test
    @DisplayName("Анонімний користувач не потрапляє в аудит")
    void anonymousFallsBackToSystem() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymous", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThat(AuditUsers.current()).isEqualTo(AuditUsers.SYSTEM);
    }

    @Test
    @DisplayName("Автентифікований користувач береться із SecurityContext")
    void authenticatedUserIsUsed() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("alice", null, List.of()));

        assertThat(AuditUsers.current()).isEqualTo("alice");
    }

    @Test
    @DisplayName("Імпорт виконується з власним identity і очищає його після завершення")
    void importListenerSetsAndClearsIdentity() {
        ImportIdentityListener listener = new ImportIdentityListener("import-job");

        listener.beforeJob(null);
        assertThat(AuditUsers.current()).isEqualTo("import-job");

        listener.afterJob(null);
        assertThat(AuditUsers.current()).isEqualTo(AuditUsers.SYSTEM);
    }
}
