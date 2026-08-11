package Resturant_system.demo.dto;

public record UpdateRestaurantRequest(
        String name,
        String branchCode,
        String address,
        String phone
) {
}
