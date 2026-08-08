package Resturant_system.demo.dto;

import java.math.BigDecimal;

public record ManagerMenuItemRequest(
        String name,
        String description,
        BigDecimal price,
        Long categoryId,
        String imageUrl,
        Boolean available,
        Integer preparationMinutes
) {
}
