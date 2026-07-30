package Resturant_system.demo.repository;

import Resturant_system.demo.entity.RestaurantTable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {

    Optional<RestaurantTable> findByTableNumberIgnoreCase(String tableNumber);

    List<RestaurantTable> findAllByOrderByTableNumberAsc();

    @Query("select t from RestaurantTable t where t.active = true or t.active is null order by t.tableNumber asc")
    List<RestaurantTable> findActiveTablesOrderByTableNumber();
}
