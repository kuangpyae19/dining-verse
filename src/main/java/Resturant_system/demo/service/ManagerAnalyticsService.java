package Resturant_system.demo.service;

import Resturant_system.demo.dto.CategorySalesPoint;
import Resturant_system.demo.dto.MenuItemSalesPoint;
import Resturant_system.demo.dto.SalesPeriodAnalyticsResponse;
import Resturant_system.demo.dto.SalesTrendPoint;
import Resturant_system.demo.entity.CustomerOrder;
import Resturant_system.demo.entity.OrderItem;
import Resturant_system.demo.entity.Payment;
import Resturant_system.demo.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ManagerAnalyticsService {

    private final PaymentRepository paymentRepository;
    private final SalesPeriodResolver periodResolver;

    public ManagerAnalyticsService(
            PaymentRepository paymentRepository,
            SalesPeriodResolver periodResolver
    ) {
        this.paymentRepository = paymentRepository;
        this.periodResolver = periodResolver;
    }

    @Transactional(readOnly = true)
    public SalesPeriodAnalyticsResponse getAnalytics(
            Long restaurantId,
            String period,
            LocalDate selectedDate,
            YearMonth selectedMonth
    ) {
        SalesPeriodResolver.Range range = periodResolver.resolve(
                period,
                selectedDate,
                selectedMonth,
                LocalDate.now()
        );

        LocalDateTime start = range.startDate().atStartOfDay();
        LocalDateTime endExclusive = range.endDateInclusive().plusDays(1).atStartOfDay();
        List<Payment> payments = paymentRepository
                .findByOrder_Restaurant_IdAndPaidAtBetweenOrderByPaidAtDesc(restaurantId, start, endExclusive);

        BigDecimal totalSales = payments.stream()
                .map(payment -> safeMoney(payment.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long billCount = payments.stream()
                .map(this::billReference)
                .distinct()
                .count();

        BigDecimal averageBill = billCount == 0
                ? BigDecimal.ZERO
                : totalSales.divide(BigDecimal.valueOf(billCount), 2, RoundingMode.HALF_UP);

        Map<String, BigDecimal> categoryTotals = new HashMap<>();
        Map<String, MenuAccumulator> itemTotals = new HashMap<>();

        for (Payment payment : payments) {
            CustomerOrder order = payment.getOrder();
            BigDecimal orderSubtotal = safeMoney(order.getTotalAmount());
            BigDecimal paymentAmount = safeMoney(payment.getAmount());
            BigDecimal ratio = orderSubtotal.signum() == 0
                    ? BigDecimal.ONE
                    : paymentAmount.divide(orderSubtotal, 8, RoundingMode.HALF_UP);

            for (OrderItem item : order.getItems()) {
                String category = item.getMenuItem() != null && item.getMenuItem().getCategory() != null
                        ? item.getMenuItem().getCategory().getName()
                        : "Other";
                String itemName = item.getMenuItem() == null ? "Unknown Item" : item.getMenuItem().getName();
                BigDecimal attributedSales = safeMoney(item.getSubtotal()).multiply(ratio);

                categoryTotals.merge(category, attributedSales, BigDecimal::add);
                itemTotals.compute(itemName, (key, current) -> {
                    MenuAccumulator accumulator = current == null
                            ? new MenuAccumulator(itemName, category)
                            : current;
                    accumulator.quantity += item.getQuantity();
                    accumulator.sales = accumulator.sales.add(attributedSales);
                    return accumulator;
                });
            }
        }

        List<CategorySalesPoint> categorySales = categoryTotals.entrySet().stream()
                .map(entry -> new CategorySalesPoint(entry.getKey(), entry.getValue().setScale(2, RoundingMode.HALF_UP)))
                .sorted((a, b) -> b.sales().compareTo(a.sales()))
                .toList();

        List<MenuItemSalesPoint> itemSales = itemTotals.values().stream()
                .sorted((a, b) -> b.sales.compareTo(a.sales))
                .map(item -> new MenuItemSalesPoint(
                        item.itemName,
                        item.category,
                        item.quantity,
                        item.sales.setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        return new SalesPeriodAnalyticsResponse(
                range.period(),
                range.label(),
                range.granularity(),
                range.startDate(),
                range.endDateInclusive(),
                totalSales.setScale(2, RoundingMode.HALF_UP),
                billCount,
                averageBill,
                payments.size(),
                buildTrend(range, payments),
                categorySales,
                itemSales
        );
    }

    private List<SalesTrendPoint> buildTrend(
            SalesPeriodResolver.Range range,
            List<Payment> payments
    ) {
        if ("HOURLY".equals(range.granularity())) {
            Map<Integer, BigDecimal> totals = new HashMap<>();
            Map<Integer, Set<String>> bills = new HashMap<>();
            for (Payment payment : payments) {
                int hour = payment.getPaidAt().getHour();
                totals.merge(hour, safeMoney(payment.getAmount()), BigDecimal::add);
                bills.computeIfAbsent(hour, ignored -> new HashSet<>()).add(billReference(payment));
            }

            List<SalesTrendPoint> points = new ArrayList<>();
            for (int hour = 0; hour < 24; hour++) {
                points.add(new SalesTrendPoint(
                        String.valueOf(hour),
                        hourLabel(hour),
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
            totals.merge(day, safeMoney(payment.getAmount()), BigDecimal::add);
            bills.computeIfAbsent(day, ignored -> new HashSet<>()).add(billReference(payment));
        }

        DateTimeFormatter labelFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
        List<SalesTrendPoint> points = new ArrayList<>();
        for (LocalDate day = range.startDate(); !day.isAfter(range.endDateInclusive()); day = day.plusDays(1)) {
            points.add(new SalesTrendPoint(
                    day.toString(),
                    day.format(labelFormat),
                    totals.getOrDefault(day, BigDecimal.ZERO),
                    bills.getOrDefault(day, Set.of()).size()
            ));
        }
        return points;
    }

    private BigDecimal safeMoney(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String billReference(Payment payment) {
        return payment.getBatchReference() == null || payment.getBatchReference().isBlank()
                ? "PAYMENT-" + payment.getId()
                : payment.getBatchReference();
    }

    private String hourLabel(int hour) {
        if (hour == 0) return "12 AM";
        if (hour < 12) return hour + " AM";
        if (hour == 12) return "12 PM";
        return (hour - 12) + " PM";
    }

    private static final class MenuAccumulator {
        private final String itemName;
        private final String category;
        private long quantity;
        private BigDecimal sales = BigDecimal.ZERO;

        private MenuAccumulator(String itemName, String category) {
            this.itemName = itemName;
            this.category = category;
        }
    }
}
