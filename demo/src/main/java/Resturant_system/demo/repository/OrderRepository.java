package Resturant_system.demo.repository;

import Resturant_system.demo.entity.CustomerOrder;
import Resturant_system.demo.entity.OrderStatus;
import Resturant_system.demo.entity.PaymentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    @EntityGraph(attributePaths = {
            "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByOrderStatusInOrderByCreatedAtAsc(
            Collection<OrderStatus> statuses
    );

    @EntityGraph(attributePaths = {
            "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByPaymentStatusOrderByCreatedAtAsc(
            PaymentStatus paymentStatus
    );

    @EntityGraph(attributePaths = {
            "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByWaiter_UsernameAndPaymentStatusOrderByCreatedAtDesc(
            String username,
            PaymentStatus paymentStatus
    );

    @EntityGraph(attributePaths = {
            "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByRestaurantTable_IdAndPaymentStatusOrderByCreatedAtAsc(
            Long tableId,
            PaymentStatus paymentStatus
    );

    @EntityGraph(attributePaths = {
            "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByPaymentStatusAndPaidAtBetweenOrderByPaidAtDesc(
            PaymentStatus paymentStatus,
            LocalDateTime start,
            LocalDateTime end
    );

    @EntityGraph(attributePaths = {"waiter"})
    List<CustomerOrder> findByCreatedAtBetweenOrderByCreatedAtDesc(
            LocalDateTime start,
            LocalDateTime end
    );

    @EntityGraph(attributePaths = {"preparedBy"})
    List<CustomerOrder> findByReadyAtBetweenOrderByReadyAtDesc(
            LocalDateTime start,
            LocalDateTime end
    );

    @EntityGraph(attributePaths = {
            "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    @Query("select distinct o from CustomerOrder o where o.id = :id")
    Optional<CustomerOrder> findDetailedById(@Param("id") Long id);

    boolean existsByRestaurantTable_IdAndPaymentStatusAndIdNot(
            Long tableId,
            PaymentStatus paymentStatus,
            Long excludedOrderId
    );

    long countByPaymentStatus(PaymentStatus paymentStatus);
}
