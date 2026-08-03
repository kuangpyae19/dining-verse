package Resturant_system.demo.dto;

import java.util.List;

public record CreateOrderRequest(
        Long tableId,
        List<CreateOrderItemRequest> items
) {
}
