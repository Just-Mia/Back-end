package com.example.printershop.report;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class ReportFormatsTest {

    private final ReportFormats formats = new ReportFormats(
            new ReportProperties("Europe/Kyiv", 10, 5, 2, "f.ttf", "b.ttf"));

    @Test
    @DisplayName("Дата з UTC переводиться у налаштовану зону")
    void convertsDateToConfiguredZone() {
        OffsetDateTime utc = OffsetDateTime.of(2026, 1, 15, 10, 30, 0, 0, ZoneOffset.UTC);

        assertThat(formats.dateTime(utc)).isEqualTo("15.01.2026 12:30");
        assertThat(formats.zoneId()).isEqualTo("Europe/Kyiv");
    }

    @Test
    @DisplayName("Дата влітку враховує літній час")
    void respectsDaylightSaving() {
        OffsetDateTime utc = OffsetDateTime.of(2026, 7, 15, 10, 30, 0, 0, ZoneOffset.UTC);

        assertThat(formats.dateTime(utc)).isEqualTo("15.07.2026 13:30");
    }

    @Test
    @DisplayName("Гроші форматуються з комою і нерозривним пробілом")
    void formatsMoney() {
        assertThat(formats.money(new BigDecimal("1234567.5"))).isEqualTo("1\u00A0234\u00A0567,50");
        assertThat(formats.money(BigDecimal.ZERO)).isEqualTo("0,00");
    }
}
