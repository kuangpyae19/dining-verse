package Resturant_system.demo.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "reservations",
        indexes = {
                @Index(
                        name = "idx_reservation_table",
                        columnList = "table_id"
                ),
                @Index(
                        name = "idx_reservation_time",
                        columnList = "reservation_at"
                ),
                @Index(
                        name = "idx_reservation_status",
                        columnList = "status"
                )
        }
)
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "table_id",
            nullable = false
    )
    private RestaurantTable restaurantTable;

    @Column(
            name = "customer_name",
            nullable = false,
            length = 100
    )
    private String customerName;

    @Column(
            name = "customer_phone",
            nullable = false,
            length = 30
    )
    private String customerPhone;

    @Column(
            name = "guest_count",
            nullable = false
    )
    private Integer guestCount;

    @Column(
            name = "reservation_at",
            nullable = false
    )
    private LocalDateTime reservationAt;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private ReservationStatus status;

    @Column(
            name = "created_by_username",
            nullable = false,
            length = 100
    )
    private String createdByUsername;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private LocalDateTime updatedAt;

    @Column(name = "checked_in_at")
    private LocalDateTime checkedInAt;

    public Reservation() {
    }

    @PrePersist
    protected void beforeInsert() {
        LocalDateTime now = LocalDateTime.now();

        createdAt = now;
        updatedAt = now;

        if (status == null) {
            status = ReservationStatus.BOOKED;
        }
    }

    @PreUpdate
    protected void beforeUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getWindowStart() {
        return reservationAt.minusMinutes(30);
    }

    public LocalDateTime getWindowEnd() {
        return reservationAt.plusHours(2);
    }

    public Long getId() {
        return id;
    }

    public RestaurantTable getRestaurantTable() {
        return restaurantTable;
    }

    public void setRestaurantTable(
            RestaurantTable restaurantTable
    ) {
        this.restaurantTable = restaurantTable;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(
            String customerName
    ) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(
            String customerPhone
    ) {
        this.customerPhone = customerPhone;
    }

    public Integer getGuestCount() {
        return guestCount;
    }

    public void setGuestCount(
            Integer guestCount
    ) {
        this.guestCount = guestCount;
    }

    public LocalDateTime getReservationAt() {
        return reservationAt;
    }

    public void setReservationAt(
            LocalDateTime reservationAt
    ) {
        this.reservationAt = reservationAt;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(
            ReservationStatus status
    ) {
        this.status = status;
    }

    public String getCreatedByUsername() {
        return createdByUsername;
    }

    public void setCreatedByUsername(
            String createdByUsername
    ) {
        this.createdByUsername = createdByUsername;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getCheckedInAt() {
        return checkedInAt;
    }

    public void setCheckedInAt(
            LocalDateTime checkedInAt
    ) {
        this.checkedInAt = checkedInAt;
    }
}