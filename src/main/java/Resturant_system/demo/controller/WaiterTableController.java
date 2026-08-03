package Resturant_system.demo.controller;

import Resturant_system.demo.dto.WaiterTableResponse;
import Resturant_system.demo.entity.Reservation;
import Resturant_system.demo.entity.RestaurantTable;
import Resturant_system.demo.entity.TableStatus;
import Resturant_system.demo.repository.RestaurantTableRepository;
import Resturant_system.demo.service.ReservationService;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/waiter/tables")
public class WaiterTableController {

    private final RestaurantTableRepository tableRepository;
    private final ReservationService reservationService;

    public WaiterTableController(
            RestaurantTableRepository tableRepository,
            ReservationService reservationService
    ) {
        this.tableRepository = tableRepository;
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<WaiterTableResponse> list() {
        return tableRepository
                .findActiveTablesOrderByTableNumber()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private WaiterTableResponse toResponse(
            RestaurantTable table
    ) {
        Optional<Reservation> blockingReservation =
                reservationService
                        .findCurrentBlockingReservation(
                                table.getId()
                        );

        /*
         * OCCUPIED has priority over reservation.
         * Existing customers can place another order.
         */
        TableStatus effectiveStatus;

        if (table.getStatus() == TableStatus.OCCUPIED) {
            effectiveStatus = TableStatus.OCCUPIED;
        } else if (blockingReservation.isPresent()) {
            effectiveStatus = TableStatus.RESERVED;
        } else {
            effectiveStatus = TableStatus.AVAILABLE;
        }

        Reservation reservation =
                blockingReservation.orElse(null);

        return new WaiterTableResponse(
                table.getId(),
                table.getTableNumber(),
                effectiveStatus,

                reservation == null
                        ? null
                        : reservation.getId(),

                reservation == null
                        ? null
                        : reservation.getCustomerName(),

                reservation == null
                        ? null
                        : reservation.getGuestCount(),

                reservation == null
                        ? null
                        : reservation.getReservationAt()
        );
    }
}
