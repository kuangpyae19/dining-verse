package Resturant_system.demo.dto;

import java.time.LocalDateTime;

public record WaiterReservationResponse(
        Long id,
        Long tableId,
        String tableNumber,
        String customerName,
        Integer guestCount,
        LocalDateTime reservationAt,
        boolean currentlyBlockingTable
) {
}