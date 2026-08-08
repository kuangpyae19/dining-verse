package Resturant_system.demo.dto;

import java.time.LocalDateTime;

public record RestaurantResponse(
        Long id,
        String name,
        String branchCode,
        String address,
        String phone,
        boolean active,
        LocalDateTime createdAt,
        long staffCount,
        String managerName,
        String managerUsername
) {
}
