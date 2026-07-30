package Resturant_system.demo.dto;

import Resturant_system.demo.entity.TableStatus;

import java.time.LocalDateTime;

public record WaiterTableResponse(
        Long id,
        String tableNumber,
        TableStatus status,
        Long reservationId,
        String reservationCustomerName,
        Integer reservationGuestCount,
        LocalDateTime reservationAt
) {
}
