package Resturant_system.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long orderId,
        Long restaurantId,
        String restaurantName,
        Long tableId,
        String tableNumber,
        Long waiterId,
        String waiterName,
        String waiterUsername,
        String orderStatus,
        String paymentStatus,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        int estimatedPrepMinutes,
        LocalDateTime estimatedReadyAt,
        LocalDateTime readyAt,
        LocalDateTime servedAt,
        LocalDateTime paidAt,
        Long preparedById,
        String preparedByName,
        String preparedByUsername,
        List<OrderItemResponse> items
) {
}
