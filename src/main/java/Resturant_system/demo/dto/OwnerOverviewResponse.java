package Resturant_system.demo.dto;

import java.math.BigDecimal;
import java.util.List;

public record OwnerOverviewResponse(
        BigDecimal totalSales,
        long restaurantCount,
        long paidOrders,
        long paidBills,
        double averageCustomerWaitMinutes,
        long lateOrders,
        List<RestaurantSalesResponse> restaurants
) {
}
