package Resturant_system.demo.dto;

public record CreateOrderItemRequest(
        Long menuItemId,
        Integer quantity,
        String note
) {

}
