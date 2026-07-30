package Resturant_system.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SalesPeriodAnalyticsResponse(
        String period,
        String label,
        String granularity,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal totalSales,
        long paidBillCount,
        BigDecimal averageBill,
        long paidOrderCount,
        List<SalesTrendPoint> trend,
        List<CategorySalesPoint> categorySales,
        List<MenuItemSalesPoint> itemSales
) {
}
