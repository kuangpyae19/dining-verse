package Resturant_system.demo.repository;

import Resturant_system.demo.entity.RestaurantTable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {

    Optional<RestaurantTable> findByTableNumberIgnoreCase(String tableNumber);
    Optional<RestaurantTable> findByRestaurant_IdAndTableNumberIgnoreCase(Long restaurantId, String tableNumber);

    List<RestaurantTable> findAllByOrderByTableNumberAsc();
    List<RestaurantTable> findByRestaurant_IdOrderByTableNumberAsc(Long restaurantId);

    @Query("select t from RestaurantTable t where (t.active = true or t.active is null) order by t.tableNumber asc")
    List<RestaurantTable> findActiveTablesOrderByTableNumber();

    @Query("select t from RestaurantTable t where t.restaurant.id = :restaurantId and (t.active = true or t.active is null) order by t.tableNumber asc")
    List<RestaurantTable> findActiveTablesByRestaurantOrderByTableNumber(@Param("restaurantId") Long restaurantId);
}
