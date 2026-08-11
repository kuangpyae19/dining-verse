package Resturant_system.demo.dto;

public record UpdateStaffRequest(
        String fullName,
        String username,
        String role,
        String password
) {
}
