package Resturant_system.demo;

import Resturant_system.demo.service.SalesPeriodResolver;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SalesPeriodResolverTest {

    private final SalesPeriodResolver resolver = new SalesPeriodResolver();

    @Test
    void resolvesWeekFromMondayThroughSunday() {
        var range = resolver.resolve("WEEK", LocalDate.of(2026, 7, 30), null, LocalDate.of(2026, 7, 30));
        assertEquals(LocalDate.of(2026, 7, 27), range.startDate());
        assertEquals(LocalDate.of(2026, 8, 2), range.endDateInclusive());
        assertEquals("DAILY", range.granularity());
    }

    @Test
    void resolvesSelectedMonth() {
        var range = resolver.resolve("MONTH", null, YearMonth.of(2026, 2), LocalDate.of(2026, 7, 30));
        assertEquals(LocalDate.of(2026, 2, 1), range.startDate());
        assertEquals(LocalDate.of(2026, 2, 28), range.endDateInclusive());
    }
}
