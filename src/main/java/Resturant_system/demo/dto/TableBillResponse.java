package Resturant_system.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record TableBillResponse(
        Long tableId,
        String tableNumber,
        BigDecimal totalAmount,
        int orderCount,
        LocalDateTime oldestOrderAt,
        List<OrderResponse> orders
) {
}
