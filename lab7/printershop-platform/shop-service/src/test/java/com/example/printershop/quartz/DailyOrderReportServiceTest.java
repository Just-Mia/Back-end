package com.example.printershop.quartz;

import com.example.printershop.domain.model.DailyOrderReport;
import com.example.printershop.repository.DailyOrderReportRepository;
import com.example.printershop.repository.OrderRepository;
import com.example.printershop.service.DailyOrderReportService;
import com.example.printershop.service.DailyOrderReportService.ReportResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)

class DailyOrderReportServiceTest {


    private static final Instant NOW = Instant.parse("2026-10-21T22:30:00Z");

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private DailyOrderReportRepository reportRepository;

    private DailyOrderReportService service() {
        return new DailyOrderReportService(orderRepository, reportRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("дата й межі доби рахуються у вказаній зоні, а не в UTC")
    void dayBoundariesFollowTheZone() {
        when(orderRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(), any())).thenReturn(4L);
        when(orderRepository.sumItemQuantity(any(), any())).thenReturn(9L);
        when(reportRepository.findById(any())).thenReturn(Optional.empty());

        ReportResult result = service().generate(1, "Europe/Kyiv");


        assertThat(result.date()).isEqualTo(LocalDate.of(2026, 10, 21));
        ArgumentCaptor<OffsetDateTime> from = ArgumentCaptor.forClass(OffsetDateTime.class);
        ArgumentCaptor<OffsetDateTime> to = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(orderRepository).countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from.capture(), to.capture());
        assertThat(from.getValue().toInstant()).isEqualTo(Instant.parse("2026-10-20T21:00:00Z"));
        assertThat(to.getValue().toInstant()).isEqualTo(Instant.parse("2026-10-21T21:00:00Z"));
    }

    @Test
    @DisplayName("новий звіт створюється")

    void createsNewReport() {
        when(orderRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(), any())).thenReturn(4L);
        when(orderRepository.sumItemQuantity(any(), any())).thenReturn(9L);
        when(reportRepository.findById(LocalDate.of(2026, 10, 21))).thenReturn(Optional.empty());

        ReportResult result = service().generate(1, "Europe/Kyiv");

        assertThat(result.changed()).isTrue();
        ArgumentCaptor<DailyOrderReport> saved = ArgumentCaptor.forClass(DailyOrderReport.class);
        verify(reportRepository).save(saved.capture());
        assertThat(saved.getValue().getOrdersCount()).isEqualTo(4);
        assertThat(saved.getValue().getItemsCount()).isEqualTo(9);
    }

    @Test
    @DisplayName("повторний запуск з тими самими числами нічого не змінює й не пише в БД")
    void secondRunWithSameNumbersChangesNothing() {
        DailyOrderReport existing = new DailyOrderReport(LocalDate.of(2026, 10, 21), 4, 9,
                OffsetDateTime.parse("2026-10-21T21:10:00Z"));
        when(orderRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(), any())).thenReturn(4L);
        when(orderRepository.sumItemQuantity(any(), any())).thenReturn(9L);
        when(reportRepository.findById(LocalDate.of(2026, 10, 21))).thenReturn(Optional.of(existing));

        ReportResult result = service().generate(1, "Europe/Kyiv");

        assertThat(result.changed()).isFalse();
        assertThat(existing.getGeneratedAt()).isEqualTo(OffsetDateTime.parse("2026-10-21T21:10:00Z"));
        verify(reportRepository, never()).save(any());
    }

    @Test
    @DisplayName("невідомий часовий пояс та від'ємний daysBack - явна помилка")
    void invalidArgumentsAreRejected() {
        assertThatThrownBy(() -> service().generate(1, "Europe/Nowhere"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Europe/Nowhere");
        assertThatThrownBy(() -> service().generate(-1, "Europe/Kyiv"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
