package Resturant_system.demo.dto;

import java.time.LocalDateTime;

public record ProfileResponse(
        Long id,
        String username,
        String fullName,
        String role,
        boolean active,
        boolean online,
        LocalDateTime lastSeenAt,
        Long restaurantId,
        String restaurantName
) {
}
