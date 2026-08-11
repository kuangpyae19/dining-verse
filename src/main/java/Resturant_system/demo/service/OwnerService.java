package Resturant_system.demo.service;

import Resturant_system.demo.dto.*;
import Resturant_system.demo.entity.*;
import Resturant_system.demo.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class OwnerService {

    private final RestaurantRepository restaurantRepository;
    private final RestaurantTableRepository tableRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final PasswordEncoder passwordEncoder;
    private final SalesPeriodResolver periodResolver;

    public OwnerService(
            RestaurantRepository restaurantRepository,
            RestaurantTableRepository tableRepository,
            UserRepository userRepository,
            PaymentRepository paymentRepository,
            PasswordEncoder passwordEncoder,
            SalesPeriodResolver periodResolver
    ) {
        this.restaurantRepository = restaurantRepository;
        this.tableRepository = tableRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.passwordEncoder = passwordEncoder;
        this.periodResolver = periodResolver;
    }

    @Transactional(readOnly = true)
    public List<RestaurantResponse> getRestaurants() {
        return restaurantRepository.findAllByOrderByNameAsc().stream()
                .map(this::toRestaurantResponse)
                .toList();
    }

    @Transactional
    public RestaurantResponse createRestaurant(CreateRestaurantRequest request) {
        validateCreateRequest(request);
        String code = request.branchCode().trim().toUpperCase(Locale.ROOT);
        if (restaurantRepository.findByBranchCodeIgnoreCase(code).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This branch code already exists.");
        }
        if (request.managerUsername() != null && !request.managerUsername().isBlank()
                && userRepository.findByUsername(request.managerUsername().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This manager username already exists.");
        }

        Restaurant restaurant = restaurantRepository.save(new Restaurant(
                request.name().trim(),
                code,
                clean(request.address()),
                clean(request.phone()),
                true
        ));

        for (int i = 1; i <= 12; i++) {
            String tableNumber = String.format("T-%02d", i);
            tableRepository.save(new RestaurantTable(
                    restaurant,
                    tableNumber,
                    i <= 2 || i >= 11 ? 4 : 6,
                    TableStatus.AVAILABLE
            ));
        }

        if (request.managerUsername() != null && !request.managerUsername().isBlank()) {
            userRepository.save(new AppUser(
                    request.managerUsername().trim(),
                    passwordEncoder.encode(request.managerPassword()),
                    request.managerFullName().trim(),
                    Role.MANAGER,
                    true,
                    restaurant
            ));
        }

        return toRestaurantResponse(restaurant);
    }


    @Transactional
    public RestaurantResponse updateRestaurant(Long restaurantId, UpdateRestaurantRequest request) {
        validateUpdateRequest(request);
        Restaurant restaurant = requiredRestaurant(restaurantId);
        String code = request.branchCode().trim().toUpperCase(Locale.ROOT);
        restaurantRepository.findByBranchCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(restaurantId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This branch code already exists.");
            }
        });
        restaurant.setName(request.name().trim());
        restaurant.setBranchCode(code);
        restaurant.setAddress(clean(request.address()));
        restaurant.setPhone(clean(request.phone()));
        return toRestaurantResponse(restaurantRepository.save(restaurant));
    }

    @Transactional
    public RestaurantResponse setRestaurantActive(Long restaurantId, boolean active) {
        Restaurant restaurant = requiredRestaurant(restaurantId);
        restaurant.setActive(active);
        return toRestaurantResponse(restaurantRepository.save(restaurant));
    }

    @Transactional(readOnly = true)
    public OwnerOverviewResponse getOverview(String period) {
        List<Restaurant> restaurants = restaurantRepository.findAllByOrderByNameAsc();
        List<RestaurantSalesResponse> sales = restaurants.stream()
                .map(restaurant -> getSalesForRestaurant(restaurant, period))
                .toList();

        BigDecimal totalSales = sales.stream()
                .map(RestaurantSalesResponse::totalSales)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long paidOrders = sales.stream().mapToLong(RestaurantSalesResponse::paidOrders).sum();
        long paidBills = sales.stream().mapToLong(RestaurantSalesResponse::paidBills).sum();
        long lateOrders = sales.stream().mapToLong(RestaurantSalesResponse::lateOrders).sum();

        double weightedWait = 0;
        long weightedOrders = 0;
        for (RestaurantSalesResponse row : sales) {
            if (row.averageCustomerWaitMinutes() > 0 && row.paidOrders() > 0) {
                weightedWait += row.averageCustomerWaitMinutes() * row.paidOrders();
                weightedOrders += row.paidOrders();
            }
        }
        double averageWait = weightedOrders == 0 ? 0 : round1(weightedWait / weightedOrders);

        return new OwnerOverviewResponse(
                totalSales,
                restaurants.stream().filter(Restaurant::isActive).count(),
                paidOrders,
                paidBills,
                averageWait,
                lateOrders,
                sales
        );
    }

    @Transactional(readOnly = true)
    public RestaurantSalesResponse getRestaurantSales(Long restaurantId, String period) {
        return getSalesForRestaurant(requiredRestaurant(restaurantId), period);
    }

    private RestaurantSalesResponse getSalesForRestaurant(Restaurant restaurant, String period) {
        SalesPeriodResolver.Range range = periodResolver.resolve(period, null, null, LocalDate.now());
        LocalDateTime start = range.startDate().atStartOfDay();
        LocalDateTime end = range.endDateInclusive().plusDays(1).atStartOfDay();
        List<Payment> payments = paymentRepository
                .findByOrder_Restaurant_IdAndPaidAtBetweenOrderByPaidAtDesc(restaurant.getId(), start, end);

        BigDecimal totalSales = payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long paidBills = payments.stream().map(this::billReference).distinct().count();
        BigDecimal averageBill = paidBills == 0
                ? BigDecimal.ZERO
                : totalSales.divide(BigDecimal.valueOf(paidBills), 2, RoundingMode.HALF_UP);

        Map<Long, CustomerOrder> distinctOrders = new LinkedHashMap<>();
        for (Payment payment : payments) distinctOrders.put(payment.getOrder().getId(), payment.getOrder());

        List<Double> waits = distinctOrders.values().stream()
                .filter(order -> order.getServedAt() != null && order.getCreatedAt() != null)
                .map(order -> Duration.between(order.getCreatedAt(), order.getServedAt()).toSeconds() / 60.0)
                .filter(value -> value >= 0)
                .toList();
        double averageWait = waits.isEmpty() ? 0 : round1(waits.stream().mapToDouble(Double::doubleValue).average().orElse(0));

        long lateOrders = distinctOrders.values().stream()
                .filter(order -> order.getReadyAt() != null && order.getEstimatedReadyAt() != null)
                .filter(order -> order.getReadyAt().isAfter(order.getEstimatedReadyAt()))
                .count();

        return new RestaurantSalesResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getBranchCode(),
                range.label(),
                range.startDate(),
                range.endDateInclusive(),
                totalSales.setScale(2, RoundingMode.HALF_UP),
                paidBills,
                distinctOrders.size(),
                averageBill,
                averageWait,
                lateOrders,
                buildTrend(range, payments)
        );
    }

    private List<SalesTrendPoint> buildTrend(SalesPeriodResolver.Range range, List<Payment> payments) {
        if ("HOURLY".equals(range.granularity())) {
            Map<Integer, BigDecimal> totals = new HashMap<>();
            Map<Integer, Set<String>> bills = new HashMap<>();
            for (Payment payment : payments) {
                int hour = payment.getPaidAt().getHour();
                totals.merge(hour, payment.getAmount(), BigDecimal::add);
                bills.computeIfAbsent(hour, ignored -> new HashSet<>()).add(billReference(payment));
            }
            List<SalesTrendPoint> points = new ArrayList<>();
            for (int hour = 0; hour < 24; hour++) {
                points.add(new SalesTrendPoint(
                        String.valueOf(hour), hourLabel(hour),
                        totals.getOrDefault(hour, BigDecimal.ZERO),
                        bills.getOrDefault(hour, Set.of()).size()
                ));
            }
            return points;
        }

        Map<LocalDate, BigDecimal> totals = new HashMap<>();
        Map<LocalDate, Set<String>> bills = new HashMap<>();
        for (Payment payment : payments) {
            LocalDate day = payment.getPaidAt().toLocalDate();
            totals.merge(day, payment.getAmount(), BigDecimal::add);
            bills.computeIfAbsent(day, ignored -> new HashSet<>()).add(billReference(payment));
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
        List<SalesTrendPoint> points = new ArrayList<>();
        for (LocalDate day = range.startDate(); !day.isAfter(range.endDateInclusive()); day = day.plusDays(1)) {
            points.add(new SalesTrendPoint(
                    day.toString(), day.format(formatter),
                    totals.getOrDefault(day, BigDecimal.ZERO),
                    bills.getOrDefault(day, Set.of()).size()
            ));
        }
        return points;
    }

    private RestaurantResponse toRestaurantResponse(Restaurant restaurant) {
        List<AppUser> managers = userRepository.findByRoleAndRestaurant_Id(Role.MANAGER, restaurant.getId());
        AppUser manager = managers.stream().filter(AppUser::isActive).findFirst().orElse(managers.stream().findFirst().orElse(null));
        return new RestaurantResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getBranchCode(),
                restaurant.getAddress(),
                restaurant.getPhone(),
                restaurant.isActive(),
                restaurant.getCreatedAt(),
                userRepository.countByRestaurant_Id(restaurant.getId()),
                manager == null ? "Unassigned" : manager.getFullName(),
                manager == null ? "" : manager.getUsername()
        );
    }

    private Restaurant requiredRestaurant(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant was not found."));
    }

    private void validateCreateRequest(CreateRestaurantRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Restaurant details are required.");
        }
        validateRestaurantFields(request.name(), request.branchCode(), request.address(), request.phone());
        boolean hasManagerUsername = request.managerUsername() != null && !request.managerUsername().isBlank();
        if (hasManagerUsername) {
            if (request.managerFullName() == null || request.managerFullName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Manager name is required when creating a manager account.");
            }
            if (request.managerPassword() == null || request.managerPassword().length() < 6) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Manager password must contain at least 6 characters.");
            }
        }
    }


    private void validateUpdateRequest(UpdateRestaurantRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Restaurant details are required.");
        }
        validateRestaurantFields(request.name(), request.branchCode(), request.address(), request.phone());
    }

    private void validateRestaurantFields(String name, String branchCode, String address, String phone) {
        String cleanName = clean(name);
        String cleanCode = clean(branchCode);
        String cleanAddress = clean(address);
        String cleanPhone = clean(phone);
        if (cleanName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Restaurant name is required.");
        }
        if (cleanName.length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Restaurant name must be 120 characters or fewer.");
        }
        if (cleanCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Branch code is required.");
        }
        if (cleanCode.length() > 30) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Branch code must be 30 characters or fewer.");
        }
        if (cleanAddress.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Address must be 255 characters or fewer.");
        }
        if (cleanPhone.length() > 40) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phone must be 40 characters or fewer.");
        }
    }

    private String billReference(Payment payment) {
        return payment.getBatchReference() == null || payment.getBatchReference().isBlank()
                ? "PAYMENT-" + payment.getId() : payment.getBatchReference();
    }

    private String hourLabel(int hour) {
        if (hour == 0) return "12 AM";
        if (hour < 12) return hour + " AM";
        if (hour == 12) return "12 PM";
        return (hour - 12) + " PM";
    }

    private String clean(String value) { return value == null ? "" : value.trim(); }
    private double round1(double value) { return Math.round(value * 10.0) / 10.0; }
}
