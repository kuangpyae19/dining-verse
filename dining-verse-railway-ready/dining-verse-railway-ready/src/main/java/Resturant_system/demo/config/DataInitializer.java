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
            RestaurantTableRepository tableRepository,
            CategoryRepository categoryRepository,
            MenuItemRepository menuItemRepository
    ) {
        return args -> {
            createUserIfMissing(userRepository, passwordEncoder, "waiter1", "waiter123", "Aung Aung", Role.WAITER);
            createUserIfMissing(userRepository, passwordEncoder, "waiter2", "waiter123", "Kaung Kaung", Role.WAITER);
            createUserIfMissing(userRepository, passwordEncoder, "waiter3", "waiter123", "Hein Hein", Role.WAITER);
            createUserIfMissing(userRepository, passwordEncoder, "waiter4", "waiter123", "Khant Khant", Role.WAITER);
            createUserIfMissing(userRepository, passwordEncoder, "cashier1", "cashier123", "Agamannon", Role.CASHIER);
            createUserIfMissing(userRepository, passwordEncoder, "kitchen1", "kitchen123", "Mimosa", Role.KITCHEN);
            createUserIfMissing(userRepository, passwordEncoder, "kitchen2", "kitchen123", "Kaizen", Role.KITCHEN);
            createUserIfMissing(userRepository, passwordEncoder, "manager1", "manager123", "Tom Hollen", Role.MANAGER);

            /*
             * Each table is checked individually. This means adding a new
             * ensureTable(...) line below will insert that table on the next
             * application start, even when older tables already exist.
             */
            ensureTable(tableRepository, "T-01", 4);
            ensureTable(tableRepository, "T-02", 4);
            ensureTable(tableRepository, "T-03", 6);
            ensureTable(tableRepository, "T-04", 6);
            ensureTable(tableRepository, "T-05", 6);
            ensureTable(tableRepository, "T-06", 6);
            ensureTable(tableRepository, "T-07", 6);
            ensureTable(tableRepository, "T-08", 6);
            ensureTable(tableRepository, "T-09", 6);
            ensureTable(tableRepository, "T-10", 6);
            ensureTable(tableRepository, "T-11", 4);
            ensureTable(tableRepository, "T-12", 4);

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

            /* Main Dish */
            upsertMenuItem(menuItemRepository, "Tofu Nway", "Tofu Nway", "3500", mainDish, "/menu-images/Tofu Nway.jpg");
            upsertMenuItem(menuItemRepository, "Shrimp Fried Rice", "Shrimp Fried Rice", "3000", mainDish, "/menu-images/Shrimp Fried Rice.jpg");
            upsertMenuItem(menuItemRepository, "Grilled Chicken", "Grilled chicken with house sauce", "6500", mainDish, "/menu-images/Sweet and Sour Chicken.jpg");
            upsertMenuItem(menuItemRepository, "Chicken Curry", "Rice served with rich chicken curry", "4500", mainDish, "/menu-images/Myanmar Chicken Curry Set.jpg");

            /* Drink */
            upsertMenuItem(menuItemRepository, "Myanmar Tea", "Traditional hot tea", "1000", drink, "/menu-images/Myanmar Milk Tea.jpg");
            upsertMenuItem(menuItemRepository, "Lime Juice", "Fresh lime juice", "1500", drink, "/menu-images/Fresh Lime Juice.jpg");
            upsertMenuItem(menuItemRepository, "Iced Coffee", "Chilled coffee with milk", "2200", drink, "/menu-images/coffee.jpg");
            upsertMenuItem(menuItemRepository, "Matcha Lattae", "Matcha Lattae", "2000", drink, "/menu-images/matcha lattae.jpg");

            /* Dessert */
            upsertMenuItem(menuItemRepository, "Chocolate Cake", "Chocolate dessert slice", "2500", dessert, "/menu-images/chocolate-cake.jpg");
            upsertMenuItem(menuItemRepository, "Fruit Salad", "Fresh seasonal fruit", "2200", dessert, "/menu-images/F.jpg");
            upsertMenuItem(menuItemRepository, "Ice Cream", "Ice cream", "2000", dessert, "/menu-images/iceCream.jpg");
            upsertMenuItem(menuItemRepository, "Caramel Pudding", "Soft pudding with caramel sauce", "2300", dessert, "/menu-images/pudding.jpg");

            /* Light Dish */
            upsertMenuItem(menuItemRepository, "Spring Rolls", "Crispy vegetable rolls", "2000", lightDish, "/menu-images/Myanmar Spring Rolls.jpg");
            upsertMenuItem(menuItemRepository, "French Fries", "Golden fried potatoes", "1800", lightDish, "/menu-images/Crispy Potato Fries.jpg");
            upsertMenuItem(menuItemRepository, "Coconut Jelly", "Coconut Jelly", "1700", lightDish, "/menu-images/CJ.jpg");
            upsertMenuItem(menuItemRepository, "Chicken Sandwich", "Chicken sandwich with fresh vegetables", "3200", lightDish, "/menu-images/sandwich.jpg");
        };
    }

    private Category getOrCreateCategory(CategoryRepository repository, String name) {
        return repository.findByNameIgnoreCase(name)
                .orElseGet(() -> repository.save(new Category(name)));
    }

    private void ensureTable(
            RestaurantTableRepository repository,
            String tableNumber,
            Integer capacity
    ) {
        if (repository.findByTableNumberIgnoreCase(tableNumber).isEmpty()) {
            repository.save(new RestaurantTable(
                    tableNumber,
                    capacity,
                    TableStatus.AVAILABLE
            ));
        }
    }

    private void upsertMenuItem(
            MenuItemRepository repository,
            String name,
            String description,
            String price,
            Category category,
            String imageUrl
    ) {
        if (repository.findByNameIgnoreCase(name).isEmpty()) {
            repository.save(new MenuItem(
                    name,
                    description,
                    new BigDecimal(price),
                    category,
                    true,
                    imageUrl
            ));
        }
    }

    private void createUserIfMissing(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            String username,
            String rawPassword,
            String fullName,
            Role role
    ) {
        if (userRepository.findByUsername(username).isEmpty()) {
            userRepository.save(new AppUser(
                    username,
                    passwordEncoder.encode(rawPassword),
                    fullName,
                    role,
                    true
            ));
        }
    }
}
