package Resturant_system.demo.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long menuItemId,
        String menuItemName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        String note,
        int preparationMinutes
) {
}
