package Resturant_system.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentHistoryResponse(
        Long paymentId,
        Long orderId,
        Long tableId,
        String tableNumber,
        String cashierName,
        String cashierUsername,
        String waiterName,
        BigDecimal amount,
        String paymentMethod,
        String batchReference,
        LocalDateTime paidAt
) {
}
