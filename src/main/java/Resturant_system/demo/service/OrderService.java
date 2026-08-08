package Resturant_system.demo.service;

import Resturant_system.demo.dto.*;
import Resturant_system.demo.entity.*;
import Resturant_system.demo.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OrderService {

    private final UserRepository userRepository;
    private final RestaurantTableRepository tableRepository;
    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final ReservationService reservationService;

    public OrderService(
            UserRepository userRepository,
            RestaurantTableRepository tableRepository,
            MenuItemRepository menuItemRepository,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            ReservationService reservationService
    ) {
        this.userRepository = userRepository;
        this.tableRepository = tableRepository;
        this.menuItemRepository = menuItemRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.reservationService = reservationService;
    }

    @Transactional(readOnly = true)
    public List<MenuItemResponse> getAvailableMenu() {
        return menuItemRepository.findAvailableMenu()
                .stream()
                .map(item -> new MenuItemResponse(
                        item.getId(),
                        item.getName(),
                        item.getDescription(),
                        item.getPrice(),
                        item.getCategory() == null ? "Other" : item.getCategory().getName(),
                        item.isAvailable(),
                        item.getImageUrl() == null || item.getImageUrl().isBlank()
                                ? "/menu-images/menu-placeholder.svg"
                                : item.getImageUrl(),
                        item.getPreparationMinutes()
                ))
                .toList();
    }

    @Transactional
    public OrderResponse createOrder(String waiterUsername, CreateOrderRequest request) {
        if (request == null || request.tableId() == null) {
            throw badRequest("Please select a restaurant table.");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw badRequest("Please add at least one menu item.");
        }

        AppUser waiter = getRequiredUser(waiterUsername, Role.WAITER, "Waiter not found.");
        Restaurant restaurant = requireRestaurant(waiter);
        RestaurantTable table = tableRepository.findById(request.tableId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Table not found."));
        ensureSameRestaurant(restaurant, table.getRestaurant(), "This table belongs to another restaurant.");

        if (table.getStatus() != TableStatus.OCCUPIED
                && reservationService.isCurrentlyReserved(table.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This table is currently reserved and cannot receive an order."
            );
        }

        CustomerOrder order = new CustomerOrder(table, waiter);
        order.setRestaurant(restaurant);
        BigDecimal total = BigDecimal.ZERO;
        List<Integer> preparationMinutes = new ArrayList<>();

        for (CreateOrderItemRequest itemRequest : request.items()) {
            if (itemRequest == null || itemRequest.menuItemId() == null) {
                throw badRequest("Every order item must contain a menu item.");
            }
            if (itemRequest.quantity() == null || itemRequest.quantity() < 1) {
                throw badRequest("Menu item quantity must be at least 1.");
            }

            MenuItem menuItem = menuItemRepository.findById(itemRequest.menuItemId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu item not found."));

            if (!menuItem.isAvailable()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, menuItem.getName() + " is currently unavailable.");
            }

            BigDecimal subtotal = menuItem.getPrice().multiply(BigDecimal.valueOf(itemRequest.quantity()));
            order.addItem(new OrderItem(
                    menuItem,
                    itemRequest.quantity(),
                    menuItem.getPrice(),
                    subtotal,
                    trimToNull(itemRequest.note())
            ));
            total = total.add(subtotal);
            preparationMinutes.add(menuItem.getPreparationMinutes());
        }

        int estimatedMinutes = PreparationTimeCalculator.estimateMinutes(preparationMinutes);
        order.setEstimatedPrepMinutes(estimatedMinutes);
        order.setEstimatedReadyAt(estimatedMinutes <= 0
                ? order.getCreatedAt()
                : order.getCreatedAt().plusMinutes(estimatedMinutes));
        order.setTotalAmount(total);
        table.setStatus(TableStatus.OCCUPIED);
        waiter.touch();

        tableRepository.save(table);
        userRepository.save(waiter);
        CustomerOrder saved = orderRepository.save(order);
        orderRepository.flush();
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getKitchenOrderResponses(String kitchenUsername) {
        AppUser kitchenUser = getRequiredUser(kitchenUsername, Role.KITCHEN, "Kitchen staff account was not found.");
        Restaurant restaurant = requireRestaurant(kitchenUser);
        return orderRepository.findByRestaurant_IdAndOrderStatusInOrderByCreatedAtAsc(
                        restaurant.getId(),
                        List.of(OrderStatus.NEW, OrderStatus.PREPARING)
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TableBillResponse> getCashierTableBills(String cashierUsername) {
        AppUser cashier = getRequiredUser(cashierUsername, Role.CASHIER, "Cashier account was not found.");
        Restaurant restaurant = requireRestaurant(cashier);
        List<CustomerOrder> unpaidOrders = orderRepository
                .findByRestaurant_IdAndPaymentStatusOrderByCreatedAtAsc(restaurant.getId(), PaymentStatus.UNPAID);

        Map<Long, List<CustomerOrder>> byTable = new LinkedHashMap<>();
        for (CustomerOrder order : unpaidOrders) {
            byTable.computeIfAbsent(order.getRestaurantTable().getId(), ignored -> new ArrayList<>()).add(order);
        }
        return byTable.values().stream().map(this::toTableBill).toList();
    }

    @Transactional
    public OrderResponse updateKitchenStatus(Long orderId, OrderStatus requestedStatus, String kitchenUsername) {
        if (requestedStatus != OrderStatus.PREPARING && requestedStatus != OrderStatus.READY) {
            throw badRequest("Kitchen status must be PREPARING or READY.");
        }

        CustomerOrder order = getDetailedOrder(orderId);
        AppUser kitchenUser = getRequiredUser(kitchenUsername, Role.KITCHEN, "Kitchen staff account was not found.");
        ensureSameRestaurant(requireRestaurant(kitchenUser), orderRestaurant(order), "This order belongs to another restaurant.");

        if (order.getOrderStatus() == OrderStatus.CANCELLED || order.getOrderStatus() == OrderStatus.SERVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order can no longer be changed by the kitchen.");
        }

        if (requestedStatus == OrderStatus.READY && order.getReadyAt() == null) {
            order.setPreparedBy(kitchenUser);
            order.setReadyAt(LocalDateTime.now());
        }

        order.setOrderStatus(requestedStatus);
        kitchenUser.touch();
        userRepository.save(kitchenUser);
        orderRepository.save(order);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse markOrderAsServed(Long orderId, String waiterUsername) {
        CustomerOrder order = getDetailedOrder(orderId);
        if (!order.getWaiter().getUsername().equals(waiterUsername)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This order does not belong to this waiter.");
        }
        if (order.getOrderStatus() != OrderStatus.READY) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order must be READY before serving.");
        }

        order.setOrderStatus(OrderStatus.SERVED);
        order.setServedAt(LocalDateTime.now());
        order.getWaiter().touch();
        userRepository.save(order.getWaiter());
        orderRepository.save(order);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getWaiterActiveOrderResponses(String waiterUsername) {
        return orderRepository
                .findByWaiter_UsernameAndPaymentStatusOrderByCreatedAtDesc(waiterUsername, PaymentStatus.UNPAID)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TableBillResponse payTable(Long tableId, String cashierUsername, TablePaymentRequest request) {
        PaymentMethod method = parsePaymentMethod(request == null ? null : request.paymentMethod());
        AppUser cashier = getRequiredUser(cashierUsername, Role.CASHIER, "Cashier account was not found.");
        Restaurant restaurant = requireRestaurant(cashier);
        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Table not found."));
        ensureSameRestaurant(restaurant, table.getRestaurant(), "This table belongs to another restaurant.");

        List<CustomerOrder> unpaidOrders = orderRepository
                .findByRestaurantTable_IdAndPaymentStatusOrderByCreatedAtAsc(tableId, PaymentStatus.UNPAID);
        if (unpaidOrders.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This table has no unpaid orders.");
        }

        LocalDateTime paidAt = LocalDateTime.now();
        String batchReference = "TABLE-" + tableId + "-" + UUID.randomUUID();
        for (CustomerOrder order : unpaidOrders) {
            order.setPaymentStatus(PaymentStatus.PAID);
            order.setPaidAt(paidAt);
            paymentRepository.save(new Payment(
                    order,
                    cashier,
                    calculatePaymentAmount(order.getTotalAmount()),
                    method,
                    batchReference,
                    paidAt
            ));
        }

        cashier.touch();
        table.setStatus(TableStatus.AVAILABLE);
        orderRepository.saveAll(unpaidOrders);
        userRepository.save(cashier);
        tableRepository.save(table);
        return toTableBill(unpaidOrders);
    }

    @Transactional
    public OrderResponse payOrder(Long orderId, String cashierUsername, PayOrderRequest request) {
        PaymentMethod method = parsePaymentMethod(request == null ? null : request.paymentMethod());
        CustomerOrder order = getDetailedOrder(orderId);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order has already been paid.");
        }

        AppUser cashier = getRequiredUser(cashierUsername, Role.CASHIER, "Cashier account was not found.");
        ensureSameRestaurant(requireRestaurant(cashier), orderRestaurant(order), "This order belongs to another restaurant.");
        LocalDateTime paidAt = LocalDateTime.now();

        paymentRepository.save(new Payment(
                order,
                cashier,
                calculatePaymentAmount(order.getTotalAmount()),
                method,
                "ORDER-" + orderId + "-" + UUID.randomUUID(),
                paidAt
        ));
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaidAt(paidAt);
        cashier.touch();

        RestaurantTable table = order.getRestaurantTable();
        boolean hasOtherUnpaidOrders = orderRepository
                .existsByRestaurantTable_IdAndPaymentStatusAndIdNot(table.getId(), PaymentStatus.UNPAID, order.getId());
        table.setStatus(hasOtherUnpaidOrders ? TableStatus.OCCUPIED : TableStatus.AVAILABLE);

        orderRepository.save(order);
        userRepository.save(cashier);
        tableRepository.save(table);
        return toResponse(order);
    }

    public OrderResponse toResponse(CustomerOrder order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getMenuItem() == null ? null : item.getMenuItem().getId(),
                        item.getMenuItem() == null ? "" : item.getMenuItem().getName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getSubtotal(),
                        item.getNote() == null ? "" : item.getNote(),
                        item.getMenuItem() == null ? 10 : item.getMenuItem().getPreparationMinutes()
                ))
                .toList();

        AppUser preparedBy = order.getPreparedBy();
        Restaurant restaurant = orderRestaurant(order);
        int estimatedMinutes = order.getEstimatedPrepMinutes() == null
                ? PreparationTimeCalculator.estimateMinutes(items.stream().map(OrderItemResponse::preparationMinutes).toList())
                : order.getEstimatedPrepMinutes();
        LocalDateTime estimatedReadyAt = order.getEstimatedReadyAt() == null
                ? order.getCreatedAt().plusMinutes(estimatedMinutes)
                : order.getEstimatedReadyAt();

        return new OrderResponse(
                order.getId(),
                restaurant == null ? null : restaurant.getId(),
                restaurant == null ? "" : restaurant.getName(),
                order.getRestaurantTable().getId(),
                order.getRestaurantTable().getTableNumber(),
                order.getWaiter().getId(),
                order.getWaiter().getFullName(),
                order.getWaiter().getUsername(),
                order.getOrderStatus().name(),
                order.getPaymentStatus().name(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                estimatedMinutes,
                estimatedReadyAt,
                order.getReadyAt(),
                order.getServedAt(),
                order.getPaidAt(),
                preparedBy == null ? null : preparedBy.getId(),
                preparedBy == null ? "" : preparedBy.getFullName(),
                preparedBy == null ? "" : preparedBy.getUsername(),
                items
        );
    }

    private TableBillResponse toTableBill(List<CustomerOrder> orders) {
        CustomerOrder first = orders.getFirst();
        BigDecimal total = orders.stream().map(CustomerOrder::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TableBillResponse(
                first.getRestaurantTable().getId(),
                first.getRestaurantTable().getTableNumber(),
                total,
                orders.size(),
                orders.stream().map(CustomerOrder::getCreatedAt).min(LocalDateTime::compareTo).orElse(null),
                orders.stream().map(this::toResponse).toList()
        );
    }

    private CustomerOrder getDetailedOrder(Long orderId) {
        return orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
    }

    private AppUser getRequiredUser(String username, Role role, String message) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, message));
        if (user.getRole() != role) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "The account role is not permitted.");
        }
        return user;
    }

    private Restaurant requireRestaurant(AppUser user) {
        if (user.getRestaurant() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This account is not assigned to a restaurant.");
        }
        return user.getRestaurant();
    }

    private Restaurant orderRestaurant(CustomerOrder order) {
        if (order.getRestaurant() != null) return order.getRestaurant();
        return order.getRestaurantTable() == null ? null : order.getRestaurantTable().getRestaurant();
    }

    private void ensureSameRestaurant(Restaurant expected, Restaurant actual, String message) {
        if (expected == null || actual == null || !Objects.equals(expected.getId(), actual.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
        }
    }

    private PaymentMethod parsePaymentMethod(String value) {
        if (value == null || value.isBlank()) throw badRequest("Payment method is required.");
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.equals("DIGITAL") || normalized.equals("MOBILE")) normalized = "MOBILE_PAY";
        try {
            return PaymentMethod.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw badRequest("Invalid payment method.");
        }
    }

    private BigDecimal calculatePaymentAmount(BigDecimal subtotal) {
        return subtotal.multiply(new BigDecimal("1.05")).setScale(0, RoundingMode.HALF_UP);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
