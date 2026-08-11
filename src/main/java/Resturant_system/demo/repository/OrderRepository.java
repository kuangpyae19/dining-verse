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
            "restaurant", "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByOrderStatusInOrderByCreatedAtAsc(Collection<OrderStatus> statuses);

    @EntityGraph(attributePaths = {
            "restaurant", "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByRestaurant_IdAndOrderStatusInOrderByCreatedAtAsc(
            Long restaurantId,
            Collection<OrderStatus> statuses
    );

    @EntityGraph(attributePaths = {
            "restaurant", "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByPaymentStatusOrderByCreatedAtAsc(PaymentStatus paymentStatus);

    @EntityGraph(attributePaths = {
            "restaurant", "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByRestaurant_IdAndPaymentStatusOrderByCreatedAtAsc(
            Long restaurantId,
            PaymentStatus paymentStatus
    );

    @EntityGraph(attributePaths = {
            "restaurant", "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByWaiter_UsernameAndPaymentStatusOrderByCreatedAtDesc(
            String username,
            PaymentStatus paymentStatus
    );

    @EntityGraph(attributePaths = {
            "restaurant", "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByRestaurantTable_IdAndPaymentStatusOrderByCreatedAtAsc(
            Long tableId,
            PaymentStatus paymentStatus
    );

    @EntityGraph(attributePaths = {
            "restaurant", "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    List<CustomerOrder> findByPaymentStatusAndPaidAtBetweenOrderByPaidAtDesc(
            PaymentStatus paymentStatus,
            LocalDateTime start,
            LocalDateTime end
    );

    @EntityGraph(attributePaths = {"restaurant", "waiter"})
    List<CustomerOrder> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = {"restaurant", "waiter"})
    List<CustomerOrder> findByRestaurant_IdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Long restaurantId,
            LocalDateTime start,
            LocalDateTime end
    );

    @EntityGraph(attributePaths = {"restaurant", "preparedBy"})
    List<CustomerOrder> findByReadyAtBetweenOrderByReadyAtDesc(LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = {"restaurant", "preparedBy"})
    List<CustomerOrder> findByRestaurant_IdAndReadyAtBetweenOrderByReadyAtDesc(
            Long restaurantId,
            LocalDateTime start,
            LocalDateTime end
    );

    @EntityGraph(attributePaths = {
            "restaurant", "restaurantTable", "waiter", "preparedBy", "items", "items.menuItem"
    })
    @Query("select distinct o from CustomerOrder o where o.id = :id")
    Optional<CustomerOrder> findDetailedById(@Param("id") Long id);

    boolean existsByRestaurantTable_IdAndPaymentStatusAndIdNot(
            Long tableId,
            PaymentStatus paymentStatus,
            Long excludedOrderId
    );

    boolean existsByWaiter_Id(Long waiterId);
    boolean existsByPreparedBy_Id(Long preparedById);

    long countByPaymentStatus(PaymentStatus paymentStatus);
    long countByRestaurant_IdAndPaymentStatus(Long restaurantId, PaymentStatus paymentStatus);
}
