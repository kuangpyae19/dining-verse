package Resturant_system.demo.repository;

import Resturant_system.demo.entity.MenuItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    @EntityGraph(attributePaths = "category")
    @Query("select m from MenuItem m where m.available = true order by m.category.name asc, m.name asc")
    List<MenuItem> findAvailableMenu();

    @EntityGraph(attributePaths = "category")
    List<MenuItem> findByAvailableTrue();

    @EntityGraph(attributePaths = "category")
    @Query("select m from MenuItem m order by m.category.name asc, m.name asc")
    List<MenuItem> findAllWithCategory();

    Optional<MenuItem> findByNameIgnoreCase(String name);
}
