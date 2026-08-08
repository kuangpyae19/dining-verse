package Resturant_system.demo.config;

import Resturant_system.demo.entity.*;
import Resturant_system.demo.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner createDemoData(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            RestaurantRepository restaurantRepository,
            RestaurantTableRepository tableRepository,
            CategoryRepository categoryRepository,
            MenuItemRepository menuItemRepository,
            OrderRepository orderRepository
    ) {
        return args -> {
            Restaurant mainRestaurant = restaurantRepository.findByBranchCodeIgnoreCase("MAIN")
                    .orElseGet(() -> restaurantRepository.save(new Restaurant(
                            "Dining Verse Main Restaurant",
                            "MAIN",
                            "Recreation Center",
                            "09123456789",
                            true
                    )));

            createUserIfMissing(userRepository, passwordEncoder, "owner1", "owner123", "Dining Verse Owner", Role.OWNER, null);
            createUserIfMissing(userRepository, passwordEncoder, "waiter1", "waiter123", "Aung Aung", Role.WAITER, mainRestaurant);
            createUserIfMissing(userRepository, passwordEncoder, "waiter2", "waiter123", "Kaung Kaung", Role.WAITER, mainRestaurant);
            createUserIfMissing(userRepository, passwordEncoder, "waiter3", "waiter123", "Hein Hein", Role.WAITER, mainRestaurant);
            createUserIfMissing(userRepository, passwordEncoder, "waiter4", "waiter123", "Khant Khant", Role.WAITER, mainRestaurant);
            createUserIfMissing(userRepository, passwordEncoder, "cashier1", "cashier123", "Agamannon", Role.CASHIER, mainRestaurant);
            createUserIfMissing(userRepository, passwordEncoder, "kitchen1", "kitchen123", "Mimosa", Role.KITCHEN, mainRestaurant);
            createUserIfMissing(userRepository, passwordEncoder, "kitchen2", "kitchen123", "Kaizen", Role.KITCHEN, mainRestaurant);
            createUserIfMissing(userRepository, passwordEncoder, "manager1", "manager123", "Tom Hollen", Role.MANAGER, mainRestaurant);

            // Safe backfill for databases created before multi-restaurant support.
            userRepository.findAll().forEach(user -> {
                if (user.getRole() != Role.OWNER && user.getRestaurant() == null) {
                    user.setRestaurant(mainRestaurant);
                    userRepository.save(user);
                }
            });

            // Backfill tables from the original single-restaurant version FIRST.
            tableRepository.findAll().forEach(table -> {
                if (table.getRestaurant() == null) {
                    table.setRestaurant(mainRestaurant);
                    tableRepository.save(table);
                }
            });

// Only create tables that do not already exist for MAIN restaurant.
            ensureTable(tableRepository, mainRestaurant, "T-01", 4);
            ensureTable(tableRepository, mainRestaurant, "T-02", 4);
            ensureTable(tableRepository, mainRestaurant, "T-03", 6);
            ensureTable(tableRepository, mainRestaurant, "T-04", 6);
            ensureTable(tableRepository, mainRestaurant, "T-05", 6);
            ensureTable(tableRepository, mainRestaurant, "T-06", 6);
            ensureTable(tableRepository, mainRestaurant, "T-07", 6);
            ensureTable(tableRepository, mainRestaurant, "T-08", 6);
            ensureTable(tableRepository, mainRestaurant, "T-09", 6);
            ensureTable(tableRepository, mainRestaurant, "T-10", 6);
            ensureTable(tableRepository, mainRestaurant, "T-11", 4);
            ensureTable(tableRepository, mainRestaurant, "T-12", 4);

            Category mainDish = categoryRepository.findByNameIgnoreCase("Main Dish")
                    .orElseGet(() -> categoryRepository.findByNameIgnoreCase("Food")
                            .map(category -> {
                                category.setName("Main Dish");
                                return categoryRepository.save(category);
                            })
                            .orElseGet(() -> categoryRepository.save(new Category("Main Dish"))));

            Category drink = getOrCreateCategory(categoryRepository, "Drink");
            Category dessert = getOrCreateCategory(categoryRepository, "Dessert");
            Category lightDish = getOrCreateCategory(categoryRepository, "Light Dish");

            upsertMenuItem(menuItemRepository, "Tofu Nway", "Tofu Nway", "3500", mainDish, "/menu-images/Tofu Nway.jpg", 12);
            upsertMenuItem(menuItemRepository, "Shrimp Fried Rice", "Shrimp Fried Rice", "3000", mainDish, "/menu-images/Shrimp Fried Rice.jpg", 15);
            upsertMenuItem(menuItemRepository, "Grilled Chicken", "Grilled chicken with house sauce", "6500", mainDish, "/menu-images/Sweet and Sour Chicken.jpg", 20);
            upsertMenuItem(menuItemRepository, "Chicken Curry", "Rice served with rich chicken curry", "4500", mainDish, "/menu-images/Myanmar Chicken Curry Set.jpg", 18);

            upsertMenuItem(menuItemRepository, "Myanmar Tea", "Traditional hot tea", "1000", drink, "/menu-images/Myanmar Milk Tea.jpg", 5);
            upsertMenuItem(menuItemRepository, "Lime Juice", "Fresh lime juice", "1500", drink, "/menu-images/Fresh Lime Juice.jpg", 4);
            upsertMenuItem(menuItemRepository, "Iced Coffee", "Chilled coffee with milk", "2200", drink, "/menu-images/coffee.jpg", 6);
            upsertMenuItem(menuItemRepository, "Matcha Lattae", "Matcha Lattae", "2000", drink, "/menu-images/matcha lattae.jpg", 6);

            upsertMenuItem(menuItemRepository, "Chocolate Cake", "Chocolate dessert slice", "2500", dessert, "/menu-images/chocolate-cake.jpg", 4);
            upsertMenuItem(menuItemRepository, "Fruit Salad", "Fresh seasonal fruit", "2200", dessert, "/menu-images/F.jpg", 7);
            upsertMenuItem(menuItemRepository, "Ice Cream", "Ice cream", "2000", dessert, "/menu-images/iceCream.jpg", 3);
            upsertMenuItem(menuItemRepository, "Caramel Pudding", "Soft pudding with caramel sauce", "2300", dessert, "/menu-images/pudding.jpg", 4);

            upsertMenuItem(menuItemRepository, "Spring Rolls", "Crispy vegetable rolls", "2000", lightDish, "/menu-images/Myanmar Spring Rolls.jpg", 10);
            upsertMenuItem(menuItemRepository, "French Fries", "Golden fried potatoes", "1800", lightDish, "/menu-images/Crispy Potato Fries.jpg", 8);
            upsertMenuItem(menuItemRepository, "Coconut Jelly", "Coconut Jelly", "1700", lightDish, "/menu-images/CJ.jpg", 3);
            upsertMenuItem(menuItemRepository, "Chicken Sandwich", "Chicken sandwich with fresh vegetables", "3200", lightDish, "/menu-images/sandwich.jpg", 12);

            // Backfill orders created before multi-restaurant support.
// All legacy orders belonged to the original MAIN restaurant.
            orderRepository.findAll().forEach(order -> {

                if (order.getRestaurant() == null) {

                    order.setRestaurant(mainRestaurant);

                    orderRepository.save(order);
                }
            });
        };
    }

    private Category getOrCreateCategory(CategoryRepository repository, String name) {
        return repository.findByNameIgnoreCase(name).orElseGet(() -> repository.save(new Category(name)));
    }

    private void ensureTable(
            RestaurantTableRepository repository,
            Restaurant restaurant,
            String tableNumber,
            Integer capacity
    ) {
        if (repository.findByRestaurant_IdAndTableNumberIgnoreCase(restaurant.getId(), tableNumber).isEmpty()) {
            repository.save(new RestaurantTable(restaurant, tableNumber, capacity, TableStatus.AVAILABLE));
        }
    }

    private void upsertMenuItem(
            MenuItemRepository repository,
            String name,
            String description,
            String price,
            Category category,
            String imageUrl,
            int preparationMinutes
    ) {
        MenuItem item = repository.findByNameIgnoreCase(name)
                .orElseGet(() -> new MenuItem(
                        name, description, new BigDecimal(price), category, true, imageUrl, preparationMinutes
                ));
        item.setPreparationMinutes(preparationMinutes);
        repository.save(item);
    }

    private void createUserIfMissing(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            String username,
            String rawPassword,
            String fullName,
            Role role,
            Restaurant restaurant
    ) {
        AppUser user = userRepository.findByUsername(username)
                .orElseGet(() -> new AppUser(
                        username,
                        passwordEncoder.encode(rawPassword),
                        fullName,
                        role,
                        true,
                        restaurant
                ));
        if (role != Role.OWNER && user.getRestaurant() == null) user.setRestaurant(restaurant);
        userRepository.save(user);
    }
}
