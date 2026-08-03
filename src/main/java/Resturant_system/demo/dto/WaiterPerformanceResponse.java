package Resturant_system.demo.dto;

import java.math.BigDecimal;

public record WaiterPerformanceResponse(
        Long waiterId,
        String username,
        String waiterName,
        long creditPoints,
        BigDecimal totalPaidSales
) {

}
