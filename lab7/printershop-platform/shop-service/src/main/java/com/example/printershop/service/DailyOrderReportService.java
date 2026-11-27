package com.example.printershop.service;

import com.example.printershop.domain.model.DailyOrderReport;
import com.example.printershop.repository.DailyOrderReportRepository;
import com.example.printershop.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;


@Slf4j
@Service
@RequiredArgsConstructor

public class DailyOrderReportService {

    public record ReportResult(LocalDate date, long ordersCount, long itemsCount, boolean changed) {
    }

    private final OrderRepository orderRepository;
    private final DailyOrderReportRepository reportRepository;
    private final Clock clock;

    @Transactional
    public ReportResult generate(int daysBack, String zoneId) {
        if (daysBack < 0) {
            throw new IllegalArgumentException("daysBack must not be negative, was " + daysBack);
        }
        ZoneId zone = parseZone(zoneId);

        OffsetDateTime now = OffsetDateTime.now(clock);
        LocalDate date = now.atZoneSameInstant(zone).toLocalDate().minusDays(daysBack);
        OffsetDateTime from = date.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime to = date.plusDays(1).atStartOfDay(zone).toOffsetDateTime();

        long orders = orderRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to);
        Long itemsOrNull = orderRepository.sumItemQuantity(from, to);
        long items = itemsOrNull == null ? 0 : itemsOrNull;


        Optional<DailyOrderReport> existing = reportRepository.findById(date);
        if (existing.isPresent()) {
            DailyOrderReport report = existing.get();
            if (report.getOrdersCount() == orders && report.getItemsCount() == items) {
                return new ReportResult(date, orders, items, false);
            }

            report.setOrdersCount(orders);
            report.setItemsCount(items);
            report.setGeneratedAt(now);
            reportRepository.save(report);

            log.info("[Report] {} updated: {} order(s), {} item(s)", date, orders, items);
            return new ReportResult(date, orders, items, true);
        }

        reportRepository.save(new DailyOrderReport(date, orders, items, now));
        log.info("[Report] {} created: {} order(s), {} item(s)", date, orders, items);
        return new ReportResult(date, orders, items, true);
    }

    private static ZoneId parseZone(String zoneId) {
        try {
            return ZoneId.of(zoneId);
        } catch (DateTimeException | NullPointerException e) {
            throw new IllegalArgumentException("Unknown time zone id '" + zoneId + "'", e);
        }
    }
}
