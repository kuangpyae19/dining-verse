package Resturant_system.demo.dto;

import Resturant_system.demo.entity.TableStatus;

public record ManagerTableResponse(
        Long id,
        String tableNumber,
        Integer capacity,
        TableStatus status,
        boolean active
) {
}
