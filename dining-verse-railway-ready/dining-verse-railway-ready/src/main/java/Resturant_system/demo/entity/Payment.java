package Resturant_system.demo.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private CustomerOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cashier_id", nullable = false)
    private AppUser cashier;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod;

    @Column(nullable = false)
    private LocalDateTime paidAt = LocalDateTime.now();

    @Column(name = "batch_reference", length = 64)
    private String batchReference;

    protected Payment() {
    }

    public Payment(CustomerOrder order, AppUser cashier, BigDecimal amount,
                   PaymentMethod paymentMethod, String batchReference, LocalDateTime paidAt) {
        this.order = order;
        this.cashier = cashier;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.batchReference = batchReference;
        this.paidAt = paidAt == null ? LocalDateTime.now() : paidAt;
    }

    public Payment(CustomerOrder order, AppUser cashier, BigDecimal amount, PaymentMethod paymentMethod) {
        this(order, cashier, amount, paymentMethod, null, LocalDateTime.now());
    }

    public Long getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public AppUser getCashier() { return cashier; }
    public BigDecimal getAmount() { return amount; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public String getBatchReference() { return batchReference; }
}
