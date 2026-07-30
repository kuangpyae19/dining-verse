package Resturant_system.demo.dto;

import java.time.LocalDateTime;

public record StaffStatusResponse(
        Long id,
        String username,
        String fullName,
        String role,
        boolean active,
        boolean online,
        LocalDateTime lastSeenAt
) {
}
