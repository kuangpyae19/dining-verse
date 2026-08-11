package Resturant_system.demo.repository;

import Resturant_system.demo.entity.Reservation;
import Resturant_system.demo.entity.ReservationStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationRepository
        extends JpaRepository<Reservation, Long> {

    @EntityGraph(attributePaths = "restaurantTable")
    List<Reservation>
    findByStatusAndReservationAtAfterOrderByReservationAtAsc(
            ReservationStatus status,
            LocalDateTime reservationAt
    );


    @EntityGraph(attributePaths = "restaurantTable")
    List<Reservation>
    findByRestaurantTable_Restaurant_IdAndStatusAndReservationAtAfterOrderByReservationAtAsc(
            Long restaurantId,
            ReservationStatus status,
            LocalDateTime reservationAt
    );

    @Query("""
        SELECT CASE WHEN COUNT(r) > 0
                    THEN true
                    ELSE false
               END
        FROM Reservation r
        WHERE r.restaurantTable.id = :tableId
          AND r.status = :status
          AND (:excludedId IS NULL OR r.id <> :excludedId)
          AND r.reservationAt > :earliestTime
          AND r.reservationAt < :latestTime
        """)
    boolean existsOverlappingReservation(
            @Param("tableId")
            Long tableId,

            @Param("status")
            ReservationStatus status,

            @Param("excludedId")
            Long excludedId,

            @Param("earliestTime")
            LocalDateTime earliestTime,

            @Param("latestTime")
            LocalDateTime latestTime
    );

    boolean existsByRestaurantTable_IdAndStatusAndReservationAtAfter(
            Long tableId,
            ReservationStatus status,
            LocalDateTime reservationAt
    );

    @EntityGraph(attributePaths = "restaurantTable")
    @Query("""
        SELECT r
        FROM Reservation r
        WHERE r.restaurantTable.id = :tableId
          AND r.status = :status
          AND r.reservationAt > :earliestTime
          AND r.reservationAt <= :latestTime
        ORDER BY r.reservationAt ASC
        """)
    List<Reservation> findCurrentBlockingReservations(
            @Param("tableId")
            Long tableId,

            @Param("status")
            ReservationStatus status,

            @Param("earliestTime")
            LocalDateTime earliestTime,

            @Param("latestTime")
            LocalDateTime latestTime
    );

    boolean existsByCreatedByUsernameIgnoreCase(String createdByUsername);
}
