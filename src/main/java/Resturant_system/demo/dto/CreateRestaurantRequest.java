package Resturant_system.demo.dto;

public record CreateRestaurantRequest(
        String name,
        String branchCode,
        String address,
        String phone,
        String managerFullName,
        String managerUsername,
        String managerPassword
) {
}
