package Resturant_system.demo.repository;

import Resturant_system.demo.entity.Restaurant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
    Optional<Restaurant> findByBranchCodeIgnoreCase(String branchCode);
    List<Restaurant> findAllByOrderByNameAsc();
}
