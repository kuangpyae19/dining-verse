package Resturant_system.demo.service;

import Resturant_system.demo.dto.*;
import Resturant_system.demo.entity.Category;
import Resturant_system.demo.entity.MenuItem;
import Resturant_system.demo.entity.RestaurantTable;
import Resturant_system.demo.entity.TableStatus;
import Resturant_system.demo.repository.CategoryRepository;
import Resturant_system.demo.repository.MenuItemRepository;
import Resturant_system.demo.repository.RestaurantTableRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service
public class ManagerCatalogService {

    private static final String PLACEHOLDER_IMAGE = "/menu-images/menu-placeholder.svg";

    private final MenuItemRepository menuItemRepository;
    private final CategoryRepository categoryRepository;
    private final RestaurantTableRepository tableRepository;
    private final ReservationService reservationService;

    public ManagerCatalogService(
            MenuItemRepository menuItemRepository,
            CategoryRepository categoryRepository,
            RestaurantTableRepository tableRepository,
            ReservationService reservationService
    ) {
        this.menuItemRepository = menuItemRepository;
        this.categoryRepository = categoryRepository;
        this.tableRepository = tableRepository;
        this.reservationService = reservationService;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories() {
        return categoryRepository.findAll().stream()
                .sorted(Comparator.comparing(Category::getName, String.CASE_INSENSITIVE_ORDER))
                .map(category -> new CategoryResponse(category.getId(), category.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ManagerMenuItemResponse> getMenuItems() {
        return menuItemRepository.findAllWithCategory().stream()
                .map(this::toMenuResponse)
                .toList();
    }

    @Transactional
    public ManagerMenuItemResponse createMenuItem(ManagerMenuItemRequest request) {
        validateMenuRequest(request);
        ensureUniqueMenuName(request.name(), null);
        Category category = requiredCategory(request.categoryId());

        MenuItem item = new MenuItem(
                request.name().trim(),
                cleanText(request.description()),
                request.price(),
                category,
                request.available() == null || request.available(),
                normalizeImage(request.imageUrl())
        );
        return toMenuResponse(menuItemRepository.save(item));
    }

    @Transactional
    public ManagerMenuItemResponse updateMenuItem(Long id, ManagerMenuItemRequest request) {
        validateMenuRequest(request);
        MenuItem item = requiredMenuItem(id);
        ensureUniqueMenuName(request.name(), id);

        item.setName(request.name().trim());
        item.setDescription(cleanText(request.description()));
        item.setPrice(request.price());
        item.setCategory(requiredCategory(request.categoryId()));
        item.setImageUrl(normalizeImage(request.imageUrl()));
        if (request.available() != null) item.setAvailable(request.available());
        return toMenuResponse(menuItemRepository.save(item));
    }

    @Transactional
    public ManagerMenuItemResponse setMenuAvailability(Long id, boolean available) {
        MenuItem item = requiredMenuItem(id);
        item.setAvailable(available);
        return toMenuResponse(menuItemRepository.save(item));
    }

    @Transactional
    public ManagerMenuItemResponse hideMenuItem(Long id) {
        return setMenuAvailability(id, false);
    }

    @Transactional(readOnly = true)
    public List<ManagerTableResponse> getTables() {
        return tableRepository.findAllByOrderByTableNumberAsc().stream()
                .map(this::toTableResponse)
                .toList();
    }

    @Transactional
    public ManagerTableResponse createTable(ManagerTableRequest request) {
        validateTableRequest(request);
        ensureUniqueTableNumber(request.tableNumber(), null);
        RestaurantTable table = new RestaurantTable(
                request.tableNumber().trim(),
                request.capacity(),
                TableStatus.AVAILABLE
        );
        table.setActive(request.active() == null || request.active());
        return toTableResponse(tableRepository.save(table));
    }

    @Transactional
    public ManagerTableResponse updateTable(Long id, ManagerTableRequest request) {
        validateTableRequest(request);
        RestaurantTable table = requiredTable(id);
        ensureUniqueTableNumber(request.tableNumber(), id);
        table.setTableNumber(request.tableNumber().trim());
        table.setCapacity(request.capacity());
        if (request.active() != null && request.active() != table.isActive()) {
            validateCanChangeActive(table, request.active());
            table.setActive(request.active());
        }
        return toTableResponse(tableRepository.save(table));
    }

    @Transactional
    public ManagerTableResponse setTableActive(Long id, boolean active) {
        RestaurantTable table = requiredTable(id);
        validateCanChangeActive(table, active);
        table.setActive(active);
        return toTableResponse(tableRepository.save(table));
    }

    @Transactional
    public ManagerTableResponse hideTable(Long id) {
        return setTableActive(id, false);
    }

    private void validateCanChangeActive(RestaurantTable table, boolean active) {
        if (active) return;
        if (table.getStatus() != TableStatus.AVAILABLE || reservationService.hasFutureBookedReservation(table.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only an available table without a booked reservation can be disabled."
            );
        }
    }

    private void validateMenuRequest(ManagerMenuItemRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw badRequest("Menu item name is required.");
        }
        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("Menu item price must be greater than zero.");
        }
        if (request.categoryId() == null) {
            throw badRequest("Menu category is required.");
        }
    }

    private void validateTableRequest(ManagerTableRequest request) {
        if (request == null || request.tableNumber() == null || request.tableNumber().isBlank()) {
            throw badRequest("Table number is required.");
        }
        if (request.capacity() == null || request.capacity() < 1 || request.capacity() > 100) {
            throw badRequest("Table capacity must be between 1 and 100.");
        }
    }

    private void ensureUniqueMenuName(String name, Long excludedId) {
        menuItemRepository.findByNameIgnoreCase(name.trim()).ifPresent(existing -> {
            if (excludedId == null || !existing.getId().equals(excludedId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A menu item with this name already exists.");
            }
        });
    }

    private void ensureUniqueTableNumber(String tableNumber, Long excludedId) {
        tableRepository.findByTableNumberIgnoreCase(tableNumber.trim()).ifPresent(existing -> {
            if (excludedId == null || !existing.getId().equals(excludedId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A table with this number already exists.");
            }
        });
    }

    private Category requiredCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu category was not found."));
    }

    private MenuItem requiredMenuItem(Long id) {
        return menuItemRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu item was not found."));
    }

    private RestaurantTable requiredTable(Long id) {
        return tableRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant table was not found."));
    }

    private ManagerMenuItemResponse toMenuResponse(MenuItem item) {
        Category category = item.getCategory();
        return new ManagerMenuItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getPrice(),
                category == null ? null : category.getId(),
                category == null ? "Unassigned" : category.getName(),
                item.isAvailable(),
                normalizeImage(item.getImageUrl())
        );
    }

    private ManagerTableResponse toTableResponse(RestaurantTable table) {
        TableStatus effectiveStatus = table.getStatus();
        if (effectiveStatus != TableStatus.OCCUPIED && reservationService.isCurrentlyReserved(table.getId())) {
            effectiveStatus = TableStatus.RESERVED;
        }
        return new ManagerTableResponse(
                table.getId(),
                table.getTableNumber(),
                table.getCapacity(),
                effectiveStatus,
                table.isActive()
        );
    }

    private String normalizeImage(String imageUrl) {
        return imageUrl == null || imageUrl.isBlank() ? PLACEHOLDER_IMAGE : imageUrl.trim();
    }

    private String cleanText(String value) {
        return value == null ? "" : value.trim();
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
