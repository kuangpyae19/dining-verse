package Resturant_system.demo.service;

import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
public class SalesPeriodResolver {

    public record Range(
            String period,
            LocalDate startDate,
            LocalDate endDateInclusive,
            String granularity,
            String label
    ) {
    }

    public Range resolve(
            String requestedPeriod,
            LocalDate selectedDate,
            YearMonth selectedMonth,
            LocalDate today
    ) {
        LocalDate currentDate = today == null ? LocalDate.now() : today;
        String period = requestedPeriod == null || requestedPeriod.isBlank()
                ? "TODAY"
                : requestedPeriod.trim().toUpperCase(Locale.ROOT);

        return switch (period) {
            case "YESTERDAY" -> dayRange("YESTERDAY", currentDate.minusDays(1), "Yesterday");
            case "DAY" -> {
                LocalDate date = selectedDate == null ? currentDate : selectedDate;
                yield dayRange("DAY", date, date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)));
            }
            case "WEEK" -> {
                LocalDate anchor = selectedDate == null ? currentDate : selectedDate;
                LocalDate monday = anchor.with(DayOfWeek.MONDAY);
                LocalDate sunday = monday.plusDays(6);
                String label = monday.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
                        + " - "
                        + sunday.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));
                yield new Range("WEEK", monday, sunday, "DAILY", label);
            }
            case "MONTH" -> {
                YearMonth month = selectedMonth != null
                        ? selectedMonth
                        : YearMonth.from(selectedDate == null ? currentDate : selectedDate);
                String label = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH));
                yield new Range("MONTH", month.atDay(1), month.atEndOfMonth(), "DAILY", label);
            }
            case "TODAY" -> dayRange("TODAY", currentDate, "Today");
            default -> throw new IllegalArgumentException("Unsupported analytics period: " + period);
        };
    }

    private Range dayRange(String period, LocalDate date, String label) {
        return new Range(period, date, date, "HOURLY", label);
    }
}
