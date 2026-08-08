package Resturant_system.demo.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customer_orders")
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id")
    private Restaurant restaurant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "table_id", nullable = false)
    private RestaurantTable restaurantTable;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "waiter_id", nullable = false)
    private AppUser waiter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prepared_by_id")
    private AppUser preparedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus orderStatus = OrderStatus.NEW;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "estimated_prep_minutes")
    private Integer estimatedPrepMinutes;

    @Column(name = "estimated_ready_at")
    private LocalDateTime estimatedReadyAt;

    private LocalDateTime readyAt;
    private LocalDateTime servedAt;
    private LocalDateTime paidAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected CustomerOrder() {
    }

    public CustomerOrder(RestaurantTable restaurantTable, AppUser waiter) {
        this.restaurantTable = restaurantTable;
        this.waiter = waiter;
        this.restaurant = restaurantTable == null ? null : restaurantTable.getRestaurant();
        this.orderStatus = OrderStatus.NEW;
        this.paymentStatus = PaymentStatus.UNPAID;
        this.totalAmount = BigDecimal.ZERO;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    protected void beforeInsert() {
        if (orderStatus == null) orderStatus = OrderStatus.NEW;
        if (paymentStatus == null) paymentStatus = PaymentStatus.UNPAID;
        if (totalAmount == null) totalAmount = BigDecimal.ZERO;
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (restaurant == null && restaurantTable != null) restaurant = restaurantTable.getRestaurant();
    }

    public Long getId() { return id; }
    public Restaurant getRestaurant() { return restaurant; }
    public RestaurantTable getRestaurantTable() { return restaurantTable; }
    public AppUser getWaiter() { return waiter; }
    public AppUser getPreparedBy() { return preparedBy; }
    public OrderStatus getOrderStatus() { return orderStatus; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Integer getEstimatedPrepMinutes() { return estimatedPrepMinutes; }
    public LocalDateTime getEstimatedReadyAt() { return estimatedReadyAt; }
    public LocalDateTime getReadyAt() { return readyAt; }
    public LocalDateTime getServedAt() { return servedAt; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public List<OrderItem> getItems() { return items; }

    public void setRestaurant(Restaurant restaurant) { this.restaurant = restaurant; }
    public void setPreparedBy(AppUser preparedBy) { this.preparedBy = preparedBy; }
    public void setOrderStatus(OrderStatus orderStatus) { this.orderStatus = orderStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public void setEstimatedPrepMinutes(Integer estimatedPrepMinutes) { this.estimatedPrepMinutes = estimatedPrepMinutes; }
    public void setEstimatedReadyAt(LocalDateTime estimatedReadyAt) { this.estimatedReadyAt = estimatedReadyAt; }
    public void setReadyAt(LocalDateTime readyAt) { this.readyAt = readyAt; }
    public void setServedAt(LocalDateTime servedAt) { this.servedAt = servedAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }

    public void addItem(OrderItem item) {
        if (item == null) return;
        items.add(item);
        item.setOrder(this);
    }

    public void removeItem(OrderItem item) {
        if (item == null) return;
        items.remove(item);
        item.setOrder(null);
    }
}
