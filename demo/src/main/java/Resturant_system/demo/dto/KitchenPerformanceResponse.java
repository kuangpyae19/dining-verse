package Resturant_system.demo.dto;

public record KitchenPerformanceResponse(
        Long kitchenId,
        String username,
        String kitchenName,
        long creditPoints
) {
}
