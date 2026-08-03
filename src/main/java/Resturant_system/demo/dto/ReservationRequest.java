package Resturant_system.demo.dto;

import java.time.LocalDateTime;

public record ReservationRequest(Long tableId,
                                 String customerName,
                                 String customerPhone,
                                 Integer guestCount,
                                 LocalDateTime reservationAt) {
}
