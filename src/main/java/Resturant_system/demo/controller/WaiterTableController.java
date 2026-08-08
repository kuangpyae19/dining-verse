package Resturant_system.demo.controller;

import Resturant_system.demo.dto.WaiterTableResponse;
import Resturant_system.demo.entity.*;
import Resturant_system.demo.repository.RestaurantTableRepository;
import Resturant_system.demo.repository.UserRepository;
import Resturant_system.demo.service.ReservationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/waiter/tables")
public class WaiterTableController {

    private final RestaurantTableRepository tableRepository;
    private final ReservationService reservationService;
    private final UserRepository userRepository;

    public WaiterTableController(
            RestaurantTableRepository tableRepository,
            ReservationService reservationService,
            UserRepository userRepository
    ) {
        this.tableRepository = tableRepository;
        this.reservationService = reservationService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<WaiterTableResponse> list(Authentication authentication) {
        AppUser user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Waiter account was not found."));
        if (user.getRestaurant() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This waiter is not assigned to a restaurant.");
        }
        return tableRepository.findActiveTablesByRestaurantOrderByTableNumber(user.getRestaurant().getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private WaiterTableResponse toResponse(RestaurantTable table) {
        Optional<Reservation> blockingReservation = reservationService.findCurrentBlockingReservation(table.getId());
        TableStatus effectiveStatus;
        if (table.getStatus() == TableStatus.OCCUPIED) effectiveStatus = TableStatus.OCCUPIED;
        else if (blockingReservation.isPresent()) effectiveStatus = TableStatus.RESERVED;
        else effectiveStatus = TableStatus.AVAILABLE;

        Reservation reservation = blockingReservation.orElse(null);
        return new WaiterTableResponse(
                table.getId(),
                table.getTableNumber(),
                effectiveStatus,
                reservation == null ? null : reservation.getId(),
                reservation == null ? null : reservation.getCustomerName(),
                reservation == null ? null : reservation.getGuestCount(),
                reservation == null ? null : reservation.getReservationAt()
        );
    }
}
