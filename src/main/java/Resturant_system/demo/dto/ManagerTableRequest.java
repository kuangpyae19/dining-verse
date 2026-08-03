package Resturant_system.demo.dto;

public record ManagerTableRequest(
        String tableNumber,
        Integer capacity,
        Boolean active
) {
}
