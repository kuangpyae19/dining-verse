package Resturant_system.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RestaurantSalesResponse(
        Long restaurantId,
        String restaurantName,
        String branchCode,
        String periodLabel,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal totalSales,
        long paidBills,
        long paidOrders,
        BigDecimal averageBill,
        double averageCustomerWaitMinutes,
        long lateOrders,
        List<SalesTrendPoint> trend
) {
}
