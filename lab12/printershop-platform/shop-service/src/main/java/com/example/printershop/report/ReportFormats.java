package com.example.printershop.report;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component
public class ReportFormats {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final ZoneId zone;

    public ReportFormats(ReportProperties properties) {
        this.zone = ZoneId.of(properties.zone());
    }

    public String zoneId() {
        return zone.getId();
    }

    public String dateTime(OffsetDateTime value) {
        if (value == null) {
            return "";
        }
        return DATE_TIME.format(value.atZoneSameInstant(zone));
    }

    public String money(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator('\u00A0');
        DecimalFormat format = new DecimalFormat("#,##0.00", symbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(value);
    }
}
