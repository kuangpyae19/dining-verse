package Resturant_system.demo.service;

import Resturant_system.demo.dto.*;
import Resturant_system.demo.entity.*;
import Resturant_system.demo.repository.OrderRepository;
import Resturant_system.demo.repository.PaymentRepository;
import Resturant_system.demo.repository.UserRepository;
import Resturant_system.demo.repository.ReservationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ManagerService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final ReservationRepository reservationRepository;
    private final StaffPresenceService presenceService;
    private final PasswordEncoder passwordEncoder;
    private final SalesAnalytics salesAnalytics = new SalesAnalytics();

    public ManagerService(
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            ReservationRepository reservationRepository,
            StaffPresenceService presenceService,
            PasswordEncoder passwordEncoder
    ) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.reservationRepository = reservationRepository;
        this.presenceService = presenceService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSummary(String managerUsername) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        List<Payment> payments = paymentRepository
                .findByOrder_Restaurant_IdAndPaidAtBetweenOrderByPaidAtDesc(restaurant.getId(), start, end);
        BigDecimal totalSales = payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        long paidBillCount = payments.stream().map(this::billReference).distinct().count();

        LocalDateTime now = LocalDateTime.now();
        List<AppUser> users = userRepository.findByRestaurant_Id(restaurant.getId());
        long onlineStaff = users.stream().filter(user -> presenceService.isOnline(user, now)).count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("restaurantId", restaurant.getId());
        result.put("restaurantName", restaurant.getName());
        result.put("todaySales", totalSales);
        result.put("paidBillCount", paidBillCount);
        result.put("paymentRecordCount", payments.size());
        result.put("unpaidOrderCount", orderRepository.countByRestaurant_IdAndPaymentStatus(restaurant.getId(), PaymentStatus.UNPAID));
        result.put("onlineStaffCount", onlineStaff);
        result.put("activeStaffCount", users.stream().filter(AppUser::isActive).count());
        return result;
    }

    @Transactional(readOnly = true)
    public DailySalesDashboardResponse getDailySalesDashboard(String managerUsername, LocalDate selectedDate) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        LocalDate date = selectedDate == null ? LocalDate.now() : selectedDate;
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        List<SalesAnalytics.PaidOrderSnapshot> snapshots = paymentRepository
                .findByOrder_Restaurant_IdAndPaidAtBetweenOrderByPaidAtDesc(restaurant.getId(), start, end)
                .stream()
                .map(this::toPaidOrderSnapshot)
                .toList();
        return salesAnalytics.summarize(date, snapshots);
    }

    @Transactional(readOnly = true)
    public List<PaymentHistoryResponse> getPayments(String managerUsername, LocalDateTime start, LocalDateTime end) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        return paymentRepository.findByOrder_Restaurant_IdAndPaidAtBetweenOrderByPaidAtDesc(restaurant.getId(), start, end)
                .stream().map(this::toPaymentResponse).toList();
    }

    @Transactional
    public StaffStatusResponse createStaff(String managerUsername, CreateStaffRequest request) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Staff account details are required.");
        }

        String fullName = request.fullName() == null ? "" : request.fullName().trim();
        String username = request.username() == null ? "" : request.username().trim();
        String password = request.password() == null ? "" : request.password();

        validateStaffIdentity(fullName, username);
        if (password.length() < 6 || password.length() > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be between 6 and 72 characters.");
        }

        final Role role;
        try {
            role = ManagerStaffRolePolicy.requireCreatable(request.role());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }

        if (userRepository.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This username already exists.");
        }

        AppUser saved = userRepository.save(new AppUser(
                username,
                passwordEncoder.encode(password),
                fullName,
                role,
                true,
                restaurant
        ));

        return new StaffStatusResponse(
                saved.getId(),
                saved.getUsername(),
                saved.getFullName(),
                saved.getRole().name(),
                saved.isActive(),
                false,
                saved.getLastSeenAt()
        );
    }

    @Transactional
    public StaffStatusResponse updateStaff(String managerUsername, Long staffId, UpdateStaffRequest request) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        AppUser staff = requiredManagedStaff(staffId, restaurant);
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Staff account details are required.");
        }

        String fullName = request.fullName() == null ? "" : request.fullName().trim();
        String username = request.username() == null ? "" : request.username().trim();
        String password = request.password() == null ? "" : request.password();

        validateStaffIdentity(fullName, username);
        final Role role;
        try {
            role = ManagerStaffRolePolicy.requireCreatable(request.role());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }

        userRepository.findByUsername(username).ifPresent(existing -> {
            if (!existing.getId().equals(staff.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This username already exists.");
            }
        });

        if (!password.isBlank() && (password.length() < 6 || password.length() > 72)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be between 6 and 72 characters.");
        }

        if (role != staff.getRole() && hasStaffHistory(staff)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This staff account has activity history, so its role cannot be changed. Keep the current role or create a new account."
            );
        }

        staff.setFullName(fullName);
        staff.setUsername(username);
        staff.setRole(role);
        if (!password.isBlank()) staff.setPasswordHash(passwordEncoder.encode(password));
        AppUser saved = userRepository.save(staff);
        return toStaffStatus(saved);
    }

    @Transactional
    public StaffStatusResponse setStaffActive(String managerUsername, Long staffId, boolean active) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        AppUser staff = requiredManagedStaff(staffId, restaurant);
        staff.setActive(active);
        return toStaffStatus(userRepository.save(staff));
    }

    @Transactional
    public StaffStatusResponse deleteStaff(String managerUsername, Long staffId) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        AppUser staff = requiredManagedStaff(staffId, restaurant);
        if (hasStaffHistory(staff)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This staff account has activity history and cannot be deleted. Disable the account instead."
            );
        }
        StaffStatusResponse snapshot = toStaffStatus(staff);
        try {
            userRepository.delete(staff);
            userRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This staff account is linked to historical records and cannot be deleted. Disable the account instead."
            );
        }
        return snapshot;
    }

    @Transactional(readOnly = true)
    public List<StaffStatusResponse> getStaff(String managerUsername) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        LocalDateTime now = LocalDateTime.now();
        return userRepository.findByRestaurant_Id(restaurant.getId()).stream()
                .sorted(Comparator.comparing((AppUser user) -> user.getRole().name()).thenComparing(AppUser::getFullName))
                .map(user -> toStaffStatus(user, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WaiterPerformanceResponse> getWaiterPerformance(
            String managerUsername,
            LocalDateTime start,
            LocalDateTime end
    ) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        List<AppUser> waiters = userRepository.findByRoleAndRestaurant_Id(Role.WAITER, restaurant.getId());
        List<CustomerOrder> createdOrders = orderRepository
                .findByRestaurant_IdAndCreatedAtBetweenOrderByCreatedAtDesc(restaurant.getId(), start, end);
        List<Payment> payments = paymentRepository
                .findByOrder_Restaurant_IdAndPaidAtBetweenOrderByPaidAtDesc(restaurant.getId(), start, end);

        Map<Long, Long> points = createdOrders.stream().collect(Collectors.groupingBy(
                order -> order.getWaiter().getId(), Collectors.counting()));
        Map<Long, BigDecimal> paidSales = payments.stream().collect(Collectors.groupingBy(
                payment -> payment.getOrder().getWaiter().getId(),
                Collectors.reducing(BigDecimal.ZERO, Payment::getAmount, BigDecimal::add)
        ));

        return waiters.stream()
                .map(waiter -> new WaiterPerformanceResponse(
                        waiter.getId(), waiter.getUsername(), waiter.getFullName(),
                        points.getOrDefault(waiter.getId(), 0L),
                        paidSales.getOrDefault(waiter.getId(), BigDecimal.ZERO)
                ))
                .sorted(Comparator.comparingLong(WaiterPerformanceResponse::creditPoints).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<KitchenPerformanceResponse> getKitchenPerformance(
            String managerUsername,
            LocalDateTime start,
            LocalDateTime end
    ) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        List<AppUser> kitchenStaff = userRepository.findByRoleAndRestaurant_Id(Role.KITCHEN, restaurant.getId());
        Map<Long, Long> points = orderRepository
                .findByRestaurant_IdAndReadyAtBetweenOrderByReadyAtDesc(restaurant.getId(), start, end)
                .stream()
                .filter(order -> order.getPreparedBy() != null)
                .collect(Collectors.groupingBy(order -> order.getPreparedBy().getId(), Collectors.counting()));

        return kitchenStaff.stream()
                .map(user -> new KitchenPerformanceResponse(
                        user.getId(), user.getUsername(), user.getFullName(), points.getOrDefault(user.getId(), 0L)
                ))
                .sorted(Comparator.comparingLong(KitchenPerformanceResponse::creditPoints).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSalesReport(
            String managerUsername,
            LocalDateTime start,
            LocalDateTime end,
            String reportType
    ) {
        Restaurant restaurant = requiredRestaurant(managerUsername);
        List<Payment> payments = paymentRepository
                .findByOrder_Restaurant_IdAndPaidAtBetweenOrderByPaidAtDesc(restaurant.getId(), start, end);
        BigDecimal totalSales = payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        long paidBillCount = payments.stream().map(this::billReference).distinct().count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("restaurantId", restaurant.getId());
        result.put("restaurantName", restaurant.getName());
        result.put("reportType", reportType);
        result.put("start", start);
        result.put("end", end);
        result.put("totalSales", totalSales);
        result.put("paidOrderCount", payments.size());
        result.put("paidBillCount", paidBillCount);
        result.put("payments", payments.stream().map(this::toPaymentResponse).toList());
        return result;
    }

    @Transactional(readOnly = true)
    public Long getRestaurantId(String username) {
        return requiredRestaurant(username).getId();
    }

    private boolean hasStaffHistory(AppUser staff) {
        return !DeletionPolicy.canDeleteStaff(
                orderRepository.existsByWaiter_Id(staff.getId()),
                orderRepository.existsByPreparedBy_Id(staff.getId()),
                paymentRepository.existsByCashier_Id(staff.getId()),
                reservationRepository.existsByCreatedByUsernameIgnoreCase(staff.getUsername())
        );
    }

    private AppUser requiredManagedStaff(Long staffId, Restaurant restaurant) {
        AppUser staff = userRepository.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff account was not found."));
        if (staff.getRestaurant() == null || !Objects.equals(staff.getRestaurant().getId(), restaurant.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This staff account belongs to another restaurant.");
        }
        try {
            ManagerStaffRolePolicy.requireManageable(staff.getRole());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, exception.getMessage());
        }
        return staff;
    }

    private void validateStaffIdentity(String fullName, String username) {
        if (fullName.length() < 2 || fullName.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Full name must be between 2 and 100 characters.");
        }
        if (!username.matches("[A-Za-z0-9._-]{3,50}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must be 3-50 characters and use only letters, numbers, dot, underscore or hyphen.");
        }
    }

    private StaffStatusResponse toStaffStatus(AppUser user) {
        return toStaffStatus(user, LocalDateTime.now());
    }

    private StaffStatusResponse toStaffStatus(AppUser user, LocalDateTime now) {
        return new StaffStatusResponse(
                user.getId(), user.getUsername(), user.getFullName(), user.getRole().name(),
                user.isActive(), presenceService.isOnline(user, now), user.getLastSeenAt()
        );
    }

    private Restaurant requiredRestaurant(String username) {
        AppUser manager = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manager account was not found."));
        if (manager.getRestaurant() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This manager is not assigned to a restaurant.");
        }
        return manager.getRestaurant();
    }

    private SalesAnalytics.PaidOrderSnapshot toPaidOrderSnapshot(Payment payment) {
        CustomerOrder order = payment.getOrder();
        List<SalesAnalytics.CategorySubtotal> categorySubtotals = order.getItems().stream()
                .map(item -> {
                    String category = "Other";
                    if (item.getMenuItem() != null && item.getMenuItem().getCategory() != null) {
                        category = item.getMenuItem().getCategory().getName();
                    }
                    return new SalesAnalytics.CategorySubtotal(category, item.getSubtotal());
                }).toList();
        List<SalesAnalytics.ItemSubtotal> itemSubtotals = order.getItems().stream()
                .map(item -> {
                    String itemName = item.getMenuItem() != null ? item.getMenuItem().getName() : "Unknown Item";
                    String category = "Other";
                    if (item.getMenuItem() != null && item.getMenuItem().getCategory() != null) {
                        category = item.getMenuItem().getCategory().getName();
                    }
                    return new SalesAnalytics.ItemSubtotal(itemName, category, item.getQuantity(), item.getSubtotal());
                }).toList();
        return new SalesAnalytics.PaidOrderSnapshot(
                payment.getPaidAt(), billReference(payment), payment.getAmount(), categorySubtotals, itemSubtotals
        );
    }

    private String billReference(Payment payment) {
        return payment.getBatchReference() == null || payment.getBatchReference().isBlank()
                ? "PAYMENT-" + payment.getId() : payment.getBatchReference();
    }

    private PaymentHistoryResponse toPaymentResponse(Payment payment) {
        CustomerOrder order = payment.getOrder();
        return new PaymentHistoryResponse(
                payment.getId(), order.getId(), order.getRestaurantTable().getId(),
                order.getRestaurantTable().getTableNumber(), payment.getCashier().getFullName(),
                payment.getCashier().getUsername(), order.getWaiter().getFullName(), payment.getAmount(),
                payment.getPaymentMethod().name(), payment.getBatchReference(), payment.getPaidAt()
        );
    }
}
