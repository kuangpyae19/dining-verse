package Resturant_system.demo.repository;

import Resturant_system.demo.entity.Payment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = {
            "order",
            "order.restaurant",
            "order.restaurantTable",
            "order.waiter",
            "order.items",
            "order.items.menuItem",
            "order.items.menuItem.category",
            "cashier"
    })
    List<Payment> findByPaidAtBetweenOrderByPaidAtDesc(LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = {
            "order",
            "order.restaurant",
            "order.restaurantTable",
            "order.waiter",
            "order.items",
            "order.items.menuItem",
            "order.items.menuItem.category",
            "cashier"
    })
    List<Payment> findByOrder_Restaurant_IdAndPaidAtBetweenOrderByPaidAtDesc(
            Long restaurantId,
            LocalDateTime start,
            LocalDateTime end
    );

    boolean existsByCashier_Id(Long cashierId);
}

