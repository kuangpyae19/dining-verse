package Resturant_system.demo.dto;

import java.math.BigDecimal;

public record MenuItemResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String category,
        boolean available,
        String imageUrl,
        int preparationMinutes
) {
}
