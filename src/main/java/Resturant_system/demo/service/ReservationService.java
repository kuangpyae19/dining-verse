package Resturant_system.demo.service;

import Resturant_system.demo.dto.*;
import Resturant_system.demo.entity.*;
import Resturant_system.demo.repository.ReservationRepository;
import Resturant_system.demo.repository.RestaurantTableRepository;
import Resturant_system.demo.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final RestaurantTableRepository tableRepository;
    private final UserRepository userRepository;

    public ReservationService(
            ReservationRepository reservationRepository,
            RestaurantTableRepository tableRepository,
            UserRepository userRepository
    ) {
        this.reservationRepository =
                reservationRepository;

        this.tableRepository =
                tableRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CashierReservationResponse create(
            ReservationRequest request,
            String cashierUsername
    ) {
        validateRequest(request, true);

        RestaurantTable table =
                getRequiredTable(request.tableId());
        ensureUserOwnsTable(cashierUsername, table);

        validateOverlap(
                table.getId(),
                request.reservationAt(),
                null
        );

        Reservation reservation =
                new Reservation();

        copyRequestToReservation(
                request,
                table,
                reservation
        );

        reservation.setStatus(
                ReservationStatus.BOOKED
        );

        reservation.setCreatedByUsername(
                cashierUsername
        );

        return toCashierResponse(
                reservationRepository.save(reservation)
        );
    }

    @Transactional
    public CashierReservationResponse update(
            Long reservationId,
            ReservationRequest request,
            String cashierUsername
    ) {
        validateRequest(request, true);

        Reservation reservation =
                getRequiredReservation(reservationId);
        ensureUserOwnsTable(cashierUsername, reservation.getRestaurantTable());

        requireBooked(reservation);

        RestaurantTable table =
                getRequiredTable(request.tableId());
        ensureUserOwnsTable(cashierUsername, table);
        ensureUserOwnsTable(cashierUsername, reservation.getRestaurantTable());

        validateOverlap(
                table.getId(),
                request.reservationAt(),
                reservationId
        );

        copyRequestToReservation(
                request,
                table,
                reservation
        );

        return toCashierResponse(
                reservationRepository.save(reservation)
        );
    }

    @Transactional
    public CashierReservationResponse cancel(
            Long reservationId,
            String cashierUsername
    ) {
        Reservation reservation =
                getRequiredReservation(reservationId);
        ensureUserOwnsTable(cashierUsername, reservation.getRestaurantTable());

        requireBooked(reservation);

        reservation.setStatus(
                ReservationStatus.CANCELLED
        );

        RestaurantTable table =
                reservation.getRestaurantTable();

        if (table.getStatus() == TableStatus.RESERVED) {
            table.setStatus(TableStatus.AVAILABLE);
            tableRepository.save(table);
        }

        return toCashierResponse(
                reservationRepository.save(reservation)
        );
    }

    @Transactional
    public CashierReservationResponse checkIn(
            Long reservationId,
            String cashierUsername
    ) {
        Reservation reservation =
                getRequiredReservation(reservationId);
        ensureUserOwnsTable(cashierUsername, reservation.getRestaurantTable());

        requireBooked(reservation);

        RestaurantTable table =
                reservation.getRestaurantTable();

        if (table.getStatus() == TableStatus.OCCUPIED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This table is already occupied."
            );
        }

        reservation.setStatus(
                ReservationStatus.CHECKED_IN
        );

        reservation.setCheckedInAt(
                LocalDateTime.now()
        );

        table.setStatus(TableStatus.OCCUPIED);

        tableRepository.save(table);

        return toCashierResponse(
                reservationRepository.save(reservation)
        );
    }

    @Transactional(readOnly = true)
    public List<CashierReservationResponse>
    getCashierReservations(String cashierUsername) {
        LocalDateTime earliestVisibleTime =
                LocalDateTime.now().minusHours(2);

        Long restaurantId = requiredRestaurantId(cashierUsername);
        return reservationRepository
                .findByRestaurantTable_Restaurant_IdAndStatusAndReservationAtAfterOrderByReservationAtAsc(
                        restaurantId,
                        ReservationStatus.BOOKED,
                        earliestVisibleTime
                )
                .stream()
                .map(this::toCashierResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WaiterReservationResponse>
    getWaiterReservations(String waiterUsername) {
        LocalDateTime earliestVisibleTime =
                LocalDateTime.now().minusHours(2);

        Long restaurantId = requiredRestaurantId(waiterUsername);
        return reservationRepository
                .findByRestaurantTable_Restaurant_IdAndStatusAndReservationAtAfterOrderByReservationAtAsc(
                        restaurantId,
                        ReservationStatus.BOOKED,
                        earliestVisibleTime
                )
                .stream()
                .map(this::toWaiterResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<Reservation>
    findCurrentBlockingReservation(Long tableId) {
        LocalDateTime now = LocalDateTime.now();

        /*
         * A booking blocks its table when:
         *
         * reservationAt - 30 minutes <= now
         * now < reservationAt + 2 hours
         *
         * Therefore reservationAt must be:
         *
         * greater than now - 2 hours
         * less than or equal to now + 30 minutes
         */
        return reservationRepository
                .findCurrentBlockingReservations(
                        tableId,
                        ReservationStatus.BOOKED,
                        now.minusHours(2),
                        now.plusMinutes(30)
                )
                .stream()
                .findFirst();
    }

    @Transactional(readOnly = true)
    public boolean isCurrentlyReserved(
            Long tableId
    ) {
        return findCurrentBlockingReservation(
                tableId
        ).isPresent();
    }

    @Transactional(readOnly = true)
    public boolean hasFutureBookedReservation(Long tableId) {
        return reservationRepository.existsByRestaurantTable_IdAndStatusAndReservationAtAfter(
                tableId,
                ReservationStatus.BOOKED,
                LocalDateTime.now().minusHours(2)
        );
    }

    private void validateRequest(
            ReservationRequest request,
            boolean requireFuture
    ) {
        if (request == null) {
            throw badRequest(
                    "Reservation information is required."
            );
        }

        if (request.tableId() == null) {
            throw badRequest(
                    "Restaurant table is required."
            );
        }

        if (
                request.customerName() == null ||
                        request.customerName().isBlank()
        ) {
            throw badRequest(
                    "Customer name is required."
            );
        }

        if (
                request.customerPhone() == null ||
                        request.customerPhone().isBlank()
        ) {
            throw badRequest(
                    "Customer phone number is required."
            );
        }

        if (
                request.guestCount() == null ||
                        request.guestCount() < 1 ||
                        request.guestCount() > 30
        ) {
            throw badRequest(
                    "Guest count must be between 1 and 30."
            );
        }

        if (request.reservationAt() == null) {
            throw badRequest(
                    "Reservation date and time are required."
            );
        }

        if (
                requireFuture &&
                        !request.reservationAt()
                                .isAfter(LocalDateTime.now())
        ) {
            throw badRequest(
                    "Reservation time must be in the future."
            );
        }
    }

    private void validateOverlap(
            Long tableId,
            LocalDateTime requestedTime,
            Long excludedReservationId
    ) {
        /*
         * Each reservation blocks 2 hours 30 minutes.
         * Equal boundary times are allowed.
         */
        LocalDateTime earliestTime =
                requestedTime
                        .minusHours(2)
                        .minusMinutes(30);

        LocalDateTime latestTime =
                requestedTime
                        .plusHours(2)
                        .plusMinutes(30);

        boolean conflict =
                reservationRepository
                        .existsOverlappingReservation(
                                tableId,
                                ReservationStatus.BOOKED,
                                excludedReservationId,
                                earliestTime,
                                latestTime
                        );

        if (conflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This table already has an overlapping reservation."
            );
        }
    }

    private void copyRequestToReservation(
            ReservationRequest request,
            RestaurantTable table,
            Reservation reservation
    ) {
        reservation.setRestaurantTable(table);

        reservation.setCustomerName(
                request.customerName().trim()
        );

        reservation.setCustomerPhone(
                request.customerPhone().trim()
        );

        reservation.setGuestCount(
                request.guestCount()
        );

        reservation.setReservationAt(
                request.reservationAt()
        );
    }

    private RestaurantTable getRequiredTable(
            Long tableId
    ) {
        return tableRepository
                .findById(tableId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Restaurant table was not found."
                        )
                );
    }

    private Reservation getRequiredReservation(
            Long reservationId
    ) {
        return reservationRepository
                .findById(reservationId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Reservation was not found."
                        )
                );
    }

    private void requireBooked(
            Reservation reservation
    ) {
        if (
                reservation.getStatus() !=
                        ReservationStatus.BOOKED
        ) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only booked reservations can be changed."
            );
        }
    }


    private Long requiredRestaurantId(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff account was not found."));
        if (user.getRestaurant() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This account is not assigned to a restaurant.");
        }
        return user.getRestaurant().getId();
    }

    private void ensureUserOwnsTable(String username, RestaurantTable table) {
        Long restaurantId = requiredRestaurantId(username);
        if (table == null || table.getRestaurant() == null || !restaurantId.equals(table.getRestaurant().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This table belongs to another restaurant.");
        }
    }

    private ResponseStatusException badRequest(
            String message
    ) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    private boolean currentlyBlocking(
            Reservation reservation
    ) {
        LocalDateTime now = LocalDateTime.now();

        return !now.isBefore(
                reservation.getWindowStart()
        ) && now.isBefore(
                reservation.getWindowEnd()
        );
    }

    private CashierReservationResponse
    toCashierResponse(
            Reservation reservation
    ) {
        RestaurantTable table =
                reservation.getRestaurantTable();

        return new CashierReservationResponse(
                reservation.getId(),
                table.getId(),
                table.getTableNumber(),
                reservation.getCustomerName(),
                reservation.getCustomerPhone(),
                reservation.getGuestCount(),
                reservation.getReservationAt(),
                reservation.getWindowStart(),
                reservation.getWindowEnd(),
                reservation.getStatus(),
                currentlyBlocking(reservation),
                reservation.getCreatedByUsername(),
                reservation.getCheckedInAt()
        );
    }

    private WaiterReservationResponse
    toWaiterResponse(
            Reservation reservation
    ) {
        RestaurantTable table =
                reservation.getRestaurantTable();

        return new WaiterReservationResponse(
                reservation.getId(),
                table.getId(),
                table.getTableNumber(),
                reservation.getCustomerName(),
                reservation.getGuestCount(),
                reservation.getReservationAt(),
                currentlyBlocking(reservation)
        );
    }
}