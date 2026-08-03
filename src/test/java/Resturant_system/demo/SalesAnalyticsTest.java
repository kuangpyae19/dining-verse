package Resturant_system.demo;

import Resturant_system.demo.service.SalesAnalytics;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SalesAnalyticsTest {

    @Test
    void groupsPaidOrdersByHourAndDistributesCategorySales() {
        SalesAnalytics analytics = new SalesAnalytics();

        var result = analytics.summarize(
                LocalDate.of(2026, 7, 15),
                List.of(
                        new SalesAnalytics.PaidOrderSnapshot(
                                LocalDateTime.of(2026, 7, 15, 12, 10),
                                "BILL-1",
                                new BigDecimal("10500"),
                                List.of(
                                        new SalesAnalytics.CategorySubtotal("Main Dish", new BigDecimal("7000")),
                                        new SalesAnalytics.CategorySubtotal("Drink", new BigDecimal("3000"))
                                )
                        ),
                        new SalesAnalytics.PaidOrderSnapshot(
                                LocalDateTime.of(2026, 7, 15, 12, 40),
                                "BILL-1",
                                new BigDecimal("5250"),
                                List.of(
                                        new SalesAnalytics.CategorySubtotal("Dessert", new BigDecimal("5000"))
                                )
                        )
                )
        );

        assertEquals(0, result.getTotalSales().compareTo(new BigDecimal("15750")));
        assertEquals(1L, result.getPaidBillCount());
        assertEquals(0, result.getHourlySales().get(12).sales().compareTo(new BigDecimal("15750")));

        BigDecimal categoryTotal = result.getCategorySales().stream()
                .map(point -> point.sales())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, categoryTotal.compareTo(new BigDecimal("15000")));
    }
}
