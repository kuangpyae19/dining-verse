package Resturant_system.demo.service;

import Resturant_system.demo.dto.*;
import Resturant_system.demo.entity.*;
import Resturant_system.demo.repository.OrderRepository;
import Resturant_system.demo.repository.PaymentRepository;
import Resturant_system.demo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final StaffPresenceService presenceService;
    private final SalesAnalytics salesAnalytics = new SalesAnalytics();

    public ManagerService(
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            StaffPresenceService presenceService
    ) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.presenceService = presenceService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSummary() {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        List<Payment> payments = paymentRepository.findByPaidAtBetweenOrderByPaidAtDesc(start, end);
        BigDecimal totalSales = payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long paidBillCount = payments.stream()
                .map(this::billReference)
                .distinct()
                .count();

        LocalDateTime now = LocalDateTime.now();
        List<AppUser> allUsers = userRepository.findAll();
        long onlineStaff = allUsers.stream()
                .filter(user -> presenceService.isOnline(user, now))
                .count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("todaySales", totalSales);
        result.put("paidBillCount", paidBillCount);
        result.put("paymentRecordCount", payments.size());
        result.put("unpaidOrderCount", orderRepository.countByPaymentStatus(PaymentStatus.UNPAID));
        result.put("onlineStaffCount", onlineStaff);
        result.put("activeStaffCount", allUsers.stream().filter(AppUser::isActive).count());
        return result;
    }

    @Transactional(readOnly = true)
    public DailySalesDashboardResponse getDailySalesDashboard(LocalDate selectedDate) {
        LocalDate date = selectedDate == null ? LocalDate.now() : selectedDate;
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = start.plusDays(1);

        List<SalesAnalytics.PaidOrderSnapshot> snapshots = paymentRepository
                .findByPaidAtBetweenOrderByPaidAtDesc(start, end)
                .stream()
                .map(this::toPaidOrderSnapshot)
                .toList();

        return salesAnalytics.summarize(date, snapshots);
    }

    @Transactional(readOnly = true)
    public List<PaymentHistoryResponse> getPayments(LocalDateTime start, LocalDateTime end) {
        return paymentRepository.findByPaidAtBetweenOrderByPaidAtDesc(start, end)
                .stream()
                .map(this::toPaymentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StaffStatusResponse> getStaff() {
        LocalDateTime now = LocalDateTime.now();
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing((AppUser user) -> user.getRole().name())
                        .thenComparing(AppUser::getFullName))
                .map(user -> new StaffStatusResponse(
                        user.getId(),
                        user.getUsername(),
                        user.getFullName(),
                        user.getRole().name(),
                        user.isActive(),
                        presenceService.isOnline(user, now),
                        user.getLastSeenAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WaiterPerformanceResponse> getWaiterPerformance(
            LocalDateTime start,
            LocalDateTime end
    ) {
        List<AppUser> waiters = userRepository.findByRole(Role.WAITER);
        List<CustomerOrder> createdOrders = orderRepository
                .findByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
        List<Payment> payments = paymentRepository
                .findByPaidAtBetweenOrderByPaidAtDesc(start, end);

        Map<Long, Long> points = createdOrders.stream()
                .collect(Collectors.groupingBy(
                        order -> order.getWaiter().getId(),
                        Collectors.counting()
                ));

        Map<Long, BigDecimal> paidSales = payments.stream()
                .collect(Collectors.groupingBy(
                        payment -> payment.getOrder().getWaiter().getId(),
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                Payment::getAmount,
                                BigDecimal::add
                        )
                ));

        return waiters.stream()
                .map(waiter -> new WaiterPerformanceResponse(
                        waiter.getId(),
                        waiter.getUsername(),
                        waiter.getFullName(),
                        points.getOrDefault(waiter.getId(), 0L),
                        paidSales.getOrDefault(waiter.getId(), BigDecimal.ZERO)
                ))
                .sorted(Comparator.comparingLong(WaiterPerformanceResponse::creditPoints).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<KitchenPerformanceResponse> getKitchenPerformance(
            LocalDateTime start,
            LocalDateTime end
    ) {
        List<AppUser> kitchenStaff = userRepository.findByRole(Role.KITCHEN);
        Map<Long, Long> points = orderRepository.findByReadyAtBetweenOrderByReadyAtDesc(start, end)
                .stream()
                .filter(order -> order.getPreparedBy() != null)
                .collect(Collectors.groupingBy(
                        order -> order.getPreparedBy().getId(),
                        Collectors.counting()
                ));

        return kitchenStaff.stream()
                .map(user -> new KitchenPerformanceResponse(
                        user.getId(),
                        user.getUsername(),
                        user.getFullName(),
                        points.getOrDefault(user.getId(), 0L)
                ))
                .sorted(Comparator.comparingLong(KitchenPerformanceResponse::creditPoints).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSalesReport(
            LocalDateTime start,
            LocalDateTime end,
            String reportType
    ) {
        List<Payment> payments = paymentRepository.findByPaidAtBetweenOrderByPaidAtDesc(start, end);
        BigDecimal totalSales = payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long paidBillCount = payments.stream()
                .map(this::billReference)
                .distinct()
                .count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reportType", reportType);
        result.put("start", start);
        result.put("end", end);
        result.put("totalSales", totalSales);
        result.put("paidOrderCount", payments.size());
        result.put("paidBillCount", paidBillCount);
        result.put("payments", payments.stream().map(this::toPaymentResponse).toList());
        return result;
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
                })
                .toList();

        List<SalesAnalytics.ItemSubtotal> itemSubtotals = order.getItems().stream()
                .map(item -> {
                    String itemName = item.getMenuItem() != null ? item.getMenuItem().getName() : "Unknown Item";
                    String category = "Other";
                    if (item.getMenuItem() != null && item.getMenuItem().getCategory() != null) {
                        category = item.getMenuItem().getCategory().getName();
                    }
                    return new SalesAnalytics.ItemSubtotal(itemName, category, item.getQuantity(), item.getSubtotal());
                })
                .toList();

        return new SalesAnalytics.PaidOrderSnapshot(
                payment.getPaidAt(),
                billReference(payment),
                payment.getAmount(),
                categorySubtotals,
                itemSubtotals
        );
    }

    private String billReference(Payment payment) {
        return payment.getBatchReference() == null || payment.getBatchReference().isBlank()
                ? "PAYMENT-" + payment.getId()
                : payment.getBatchReference();
    }

    private PaymentHistoryResponse toPaymentResponse(Payment payment) {
        CustomerOrder order = payment.getOrder();
        return new PaymentHistoryResponse(
                payment.getId(),
                order.getId(),
                order.getRestaurantTable().getId(),
                order.getRestaurantTable().getTableNumber(),
                payment.getCashier().getFullName(),
                payment.getCashier().getUsername(),
                order.getWaiter().getFullName(),
                payment.getAmount(),
                payment.getPaymentMethod().name(),
                payment.getBatchReference(),
                payment.getPaidAt()
        );
    }
}
