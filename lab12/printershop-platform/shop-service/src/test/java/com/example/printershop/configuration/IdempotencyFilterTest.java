package com.example.printershop.configuration;

import com.example.printershop.domain.model.IdempotencyRecord;
import com.example.printershop.repository.IdempotencyRecordRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdempotencyFilterTest {

    private static final String KEY = "key-1";

    @Mock
    private IdempotencyRecordRepository repository;

    private IdempotencyFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        filter = new IdempotencyFilter(repository);
        request = new MockHttpServletRequest("POST", "/api/orders");
        request.setRequestURI("/api/orders");
        request.addHeader(IdempotencyFilter.HEADER, KEY);
        response = new MockHttpServletResponse();
        authenticate("customer");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("перший запит виконується   2xx-відповідь зберігається")
    void firstRequest_isProcessedAndStored() throws Exception {
        IdempotencyRecord record = pending(1L);
        when(repository.findByUsernameAndIdempotencyKey("customer", KEY)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(IdempotencyRecord.class))).thenReturn(record);
        FilterChain chain = chainResponding(200, "{\"id\":7}");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(any(), any());
        verify(repository).save(record);
        assertThat(record.getStatusCode()).isEqualTo(200);
        assertThat(record.getResponseBody()).isEqualTo("{\"id\":7}");
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo("{\"id\":7}");
    }

    @Test
    @DisplayName("повторний запит з тим самим ключем отримує збережену відповідь без виклику ланцюга")
    void repeatedRequest_returnsStoredResponse() throws Exception {
        IdempotencyRecord stored = pending(1L);
        stored.setStatusCode(200);
        stored.setContentType("application/json");
        stored.setResponseBody("{\"id\":7}");
        when(repository.findByUsernameAndIdempotencyKey("customer", KEY)).thenReturn(Optional.of(stored));
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verifyNoInteractions(chain);
        verify(repository, never()).saveAndFlush(any());
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo("{\"id\":7}");
    }

    @Test
    @DisplayName("той самий ключ від іншого користувача — окремий запит")
    void sameKeyFromAnotherUser_isProcessedSeparately() throws Exception {
        authenticate("other");
        IdempotencyRecord record = pending(2L);
        when(repository.findByUsernameAndIdempotencyKey("other", KEY)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(IdempotencyRecord.class))).thenReturn(record);
        FilterChain chain = chainResponding(200, "{\"id\":8}");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(any(), any());
        verify(repository).findByUsernameAndIdempotencyKey("other", KEY);
        assertThat(response.getContentAsString()).isEqualTo("{\"id\":8}");
    }

    @Test
    @DisplayName("відповідь 5xx не зберігається, запис ключа видаляється")
    void serverError_isNotStored() throws Exception {
        IdempotencyRecord record = pending(3L);
        when(repository.findByUsernameAndIdempotencyKey("customer", KEY)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(IdempotencyRecord.class))).thenReturn(record);
        FilterChain chain = chainResponding(503, "{\"message\":\"down\"}");

        filter.doFilter(request, response, chain);

        verify(repository).deleteById(3L);
        verify(repository, never()).save(any());
        assertThat(response.getStatus()).isEqualTo(503);
    }

    @Test
    @DisplayName("виняток під час обробки звільняє ключ")
    void exception_releasesKey() throws Exception {
        IdempotencyRecord record = pending(4L);
        when(repository.findByUsernameAndIdempotencyKey("customer", KEY)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(IdempotencyRecord.class))).thenReturn(record);
        FilterChain chain = mock(FilterChain.class);
        doAnswer(invocation -> {
            throw new IllegalStateException("boom");
        }).when(chain).doFilter(any(), any());

        assertThatThrownBy(() -> filter.doFilter(request, response, chain))
                .isInstanceOf(IllegalStateException.class);

        verify(repository).deleteById(4L);
    }

    @Test
    @DisplayName("запит ще виконується — 409")
    void inProgress_returnsConflict() throws Exception {
        when(repository.findByUsernameAndIdempotencyKey("customer", KEY)).thenReturn(Optional.of(pending(5L)));
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verifyNoInteractions(chain);
        assertThat(response.getStatus()).isEqualTo(409);
    }

    @Test
    @DisplayName("без заголовка Idempotency-Key запит працює у звичному режимі")
    void withoutHeader_passesThrough() throws Exception {
        MockHttpServletRequest plain = new MockHttpServletRequest("POST", "/api/orders");
        plain.setRequestURI("/api/orders");
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(plain, response, chain);

        verify(chain).doFilter(plain, response);
        verifyNoInteractions(repository);
    }

    private static IdempotencyRecord pending(Long id) {
        IdempotencyRecord record = new IdempotencyRecord("customer", KEY, OffsetDateTime.now());
        record.setId(id);
        return record;
    }

    private static void authenticate(String username) {
        TestingAuthenticationToken auth = new TestingAuthenticationToken(username, "n/a", "ROLE_USER");
        auth.setAuthenticated(true);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private static FilterChain chainResponding(int status, String body) throws Exception {
        FilterChain chain = mock(FilterChain.class);
        doAnswer(invocation -> {
            HttpServletResponse target = invocation.getArgument(1);
            target.setStatus(status);
            target.setContentType("application/json");
            target.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
            return null;
        }).when(chain).doFilter(any(), any());
        return chain;
    }
}
