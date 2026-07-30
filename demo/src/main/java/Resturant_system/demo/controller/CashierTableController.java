package Resturant_system.demo.controller;

import Resturant_system.demo.dto.CashierTableResponse;
import Resturant_system.demo.entity.Reservation;
import Resturant_system.demo.entity.RestaurantTable;
import Resturant_system.demo.entity.TableStatus;
import Resturant_system.demo.repository.RestaurantTableRepository;
import Resturant_system.demo.service.ReservationService;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/cashier/tables")
public class CashierTableController {

    private final RestaurantTableRepository tableRepository;
    private final ReservationService reservationService;

    public CashierTableController(
            RestaurantTableRepository tableRepository,
            ReservationService reservationService
    ) {
        this.tableRepository = tableRepository;
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<CashierTableResponse> list() {
        return tableRepository
                .findActiveTablesOrderByTableNumber()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private CashierTableResponse toResponse(
            RestaurantTable table
    ) {
        Optional<Reservation> blockingReservation =
                reservationService
                        .findCurrentBlockingReservation(
                                table.getId()
                        );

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

        return new CashierTableResponse(
                table.getId(),
                table.getTableNumber(),
                table.getCapacity(),
                effectiveStatus,

                reservation == null
                        ? null
                        : reservation.getId(),

                reservation == null
                        ? null
                        : reservation.getCustomerName(),

                reservation == null
                        ? null
                        : reservation.getCustomerPhone(),

                reservation == null
                        ? null
                        : reservation.getGuestCount(),

                reservation == null
                        ? null
                        : reservation.getReservationAt()
        );
    }
}