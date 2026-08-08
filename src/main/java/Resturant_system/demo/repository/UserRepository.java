package Resturant_system.demo.repository;

import Resturant_system.demo.entity.AppUser;
import Resturant_system.demo.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);
    List<AppUser> findByRole(Role role);
    List<AppUser> findByRestaurant_Id(Long restaurantId);
    List<AppUser> findByRoleAndRestaurant_Id(Role role, Long restaurantId);
    long countByRestaurant_Id(Long restaurantId);
}
