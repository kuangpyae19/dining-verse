package Resturant_system.demo.entity;

import jakarta.persistence.*;

@Entity
@Table(
        name = "restaurant_tables",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_restaurant_table_number",
                columnNames = {"restaurant_id", "table_number"}
        )
)
public class RestaurantTable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id")
    private Restaurant restaurant;

    @Column(name = "table_number", nullable = false)
    private String tableNumber;

    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TableStatus status;

    @Column(name = "active")
    private Boolean active = true;

    protected RestaurantTable() {
    }

    public RestaurantTable(String tableNumber, Integer capacity, TableStatus status) {
        this(null, tableNumber, capacity, status);
    }

    public RestaurantTable(Restaurant restaurant, String tableNumber, Integer capacity, TableStatus status) {
        this.restaurant = restaurant;
        this.tableNumber = tableNumber;
        this.capacity = capacity;
        this.status = status;
    }

    public Long getId() { return id; }
    public Restaurant getRestaurant() { return restaurant; }
    public String getTableNumber() { return tableNumber; }
    public Integer getCapacity() { return capacity; }
    public TableStatus getStatus() { return status; }

    public void setRestaurant(Restaurant restaurant) { this.restaurant = restaurant; }
    public void setTableNumber(String tableNumber) { this.tableNumber = tableNumber; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public void setStatus(TableStatus status) { this.status = status; }

    public boolean isActive() { return active == null || active; }
    public void setActive(boolean active) { this.active = active; }
}
