package Resturant_system.demo.dto;

public record CreateStaffRequest(
        String fullName,
        String username,
        String password,
        String role
) {
}
