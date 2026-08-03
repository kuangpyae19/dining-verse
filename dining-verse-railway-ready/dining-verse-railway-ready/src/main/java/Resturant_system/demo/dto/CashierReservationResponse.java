package Resturant_system.demo.dto;

import Resturant_system.demo.entity.ReservationStatus;

import java.time.LocalDateTime;

public record CashierReservationResponse(
        Long id,
        Long tableId,
        String tableNumber,
        String customerName,
        String customerPhone,
        Integer guestCount,
        LocalDateTime reservationAt,
        LocalDateTime windowStart,
        LocalDateTime windowEnd,
        ReservationStatus status,
        boolean currentlyBlockingTable,
        String createdByUsername,
        LocalDateTime checkedInAt
) {
}