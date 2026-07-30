package Resturant_system.demo.dto;

import Resturant_system.demo.entity.TableStatus;

import java.time.LocalDateTime;

public record CashierTableResponse(
        Long id,
        String tableNumber,
        Integer capacity,
        TableStatus status,
        Long reservationId,
        String reservationCustomerName,
        String reservationCustomerPhone,
        Integer reservationGuestCount,
        LocalDateTime reservationAt
) {
}
