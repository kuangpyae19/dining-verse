package Resturant_system.demo.controller;

import Resturant_system.demo.dto.CashierReservationResponse;
import Resturant_system.demo.dto.ReservationRequest;
import Resturant_system.demo.service.ReservationService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cashier/reservations")
public class CashierReservationController {

    private final ReservationService reservationService;

    public CashierReservationController(
            ReservationService reservationService
    ) {
        this.reservationService =
                reservationService;
    }

    @GetMapping
    public List<CashierReservationResponse> list(Authentication authentication) {
        return reservationService
                .getCashierReservations(authentication.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CashierReservationResponse create(
            @RequestBody ReservationRequest request,
            Authentication authentication
    ) {
        return reservationService.create(
                request,
                authentication.getName()
        );
    }

    @PutMapping("/{reservationId}")
    public CashierReservationResponse update(
            @PathVariable Long reservationId,
            @RequestBody ReservationRequest request,
            Authentication authentication
    ) {
        return reservationService.update(
                reservationId,
                request,
                authentication.getName()
        );
    }

    @PutMapping("/{reservationId}/cancel")
    public CashierReservationResponse cancel(
            @PathVariable Long reservationId,
            Authentication authentication
    ) {
        return reservationService.cancel(
                reservationId,
                authentication.getName()
        );
    }

    @PutMapping("/{reservationId}/check-in")
    public CashierReservationResponse checkIn(
            @PathVariable Long reservationId,
            Authentication authentication
    ) {
        return reservationService.checkIn(
                reservationId,
                authentication.getName()
        );
    }
}