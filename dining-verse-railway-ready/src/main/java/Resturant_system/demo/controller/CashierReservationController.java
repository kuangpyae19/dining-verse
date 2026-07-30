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
    public List<CashierReservationResponse> list() {
        return reservationService
                .getCashierReservations();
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
            @RequestBody ReservationRequest request
    ) {
        return reservationService.update(
                reservationId,
                request
        );
    }

    @PutMapping("/{reservationId}/cancel")
    public CashierReservationResponse cancel(
            @PathVariable Long reservationId
    ) {
        return reservationService.cancel(
                reservationId
        );
    }

    @PutMapping("/{reservationId}/check-in")
    public CashierReservationResponse checkIn(
            @PathVariable Long reservationId
    ) {
        return reservationService.checkIn(
                reservationId
        );
    }
}