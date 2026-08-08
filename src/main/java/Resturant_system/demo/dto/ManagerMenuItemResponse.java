package Resturant_system.demo.dto;

import java.math.BigDecimal;

public record ManagerMenuItemResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        Long categoryId,
        String categoryName,
        boolean available,
        String imageUrl,
        int preparationMinutes
) {
}
