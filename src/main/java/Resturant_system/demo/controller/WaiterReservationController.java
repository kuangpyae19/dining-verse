package Resturant_system.demo.controller;

import Resturant_system.demo.dto.WaiterReservationResponse;
import Resturant_system.demo.service.ReservationService;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/api/waiter/reservations")
public class WaiterReservationController {

    private final ReservationService reservationService;

    public WaiterReservationController(
            ReservationService reservationService
    ) {
        this.reservationService =
                reservationService;
    }

    @GetMapping
    public List<WaiterReservationResponse> list(Authentication authentication) {
        return reservationService
                .getWaiterReservations(authentication.getName());
    }
}
