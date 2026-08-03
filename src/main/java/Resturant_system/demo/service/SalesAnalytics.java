package Resturant_system.demo.service;

import Resturant_system.demo.dto.CategorySalesPoint;
import Resturant_system.demo.dto.DailySalesDashboardResponse;
import Resturant_system.demo.dto.HourlySalesPoint;
import Resturant_system.demo.dto.MenuItemSalesPoint;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SalesAnalytics {

    public record ItemSubtotal(
            String itemName,
            String category,
            long quantity,
            BigDecimal subtotal
    ) {}

    public record CategorySubtotal(
            String category,
            BigDecimal subtotal
    ) {}

    public record PaidOrderSnapshot(
            LocalDateTime paidAt,
            String billReference,
            BigDecimal amount,
            List<CategorySubtotal> categorySubtotals,
            List<ItemSubtotal> itemSubtotals
    ) {
        // Overloaded constructor for backwards-compatibility without item breakdown
        public PaidOrderSnapshot(LocalDateTime paidAt, String billReference, BigDecimal amount, List<CategorySubtotal> categorySubtotals) {
            this(paidAt, billReference, amount, categorySubtotals, List.of());
        }
    }

    public DailySalesDashboardResponse summarize(LocalDate date, List<PaidOrderSnapshot> snapshots) {
        DailySalesDashboardResponse dashboard = new DailySalesDashboardResponse();
        dashboard.setDate(date);

        if (snapshots == null || snapshots.isEmpty()) {
            dashboard.setTotalSales(BigDecimal.ZERO);
            dashboard.setPaidBillCount(0);
            dashboard.setAverageBill(BigDecimal.ZERO);
            dashboard.setOrderCount(0);
            dashboard.setHourlySales(defaultHourlySales());
            dashboard.setCategorySales(List.of());
            dashboard.setItemSales(List.of());
            return dashboard;
        }

        BigDecimal totalSales = BigDecimal.ZERO;
        Map<Integer, BigDecimal> hourlySalesMap = new HashMap<>();
        Map<Integer, Integer> hourlyBillCountMap = new HashMap<>();
        Map<String, BigDecimal> categorySalesMap = new HashMap<>();
        Map<String, MenuItemSalesPoint> itemSalesMap = new HashMap<>();

        long uniqueBillsCount = snapshots.stream()
                .map(PaidOrderSnapshot::billReference)
                .distinct()
                .count();

        for (PaidOrderSnapshot snapshot : snapshots) {
            BigDecimal amount = snapshot.amount() != null ? snapshot.amount() : BigDecimal.ZERO;
            totalSales = totalSales.add(amount);

            LocalDateTime paidAt = snapshot.paidAt() != null ? snapshot.paidAt() : date.atStartOfDay();
            int hour = paidAt.getHour();

            hourlySalesMap.put(hour, hourlySalesMap.getOrDefault(hour, BigDecimal.ZERO).add(amount));
            hourlyBillCountMap.put(hour, hourlyBillCountMap.getOrDefault(hour, 0) + 1);

            // Category Subtotals
            if (snapshot.categorySubtotals() != null) {
                for (CategorySubtotal categorySub : snapshot.categorySubtotals()) {
                    String catName = categorySub.category() != null ? categorySub.category() : "Other";
                    BigDecimal subAmount = categorySub.subtotal() != null ? categorySub.subtotal() : BigDecimal.ZERO;

                    categorySalesMap.put(
                            catName,
                            categorySalesMap.getOrDefault(catName, BigDecimal.ZERO).add(subAmount)
                    );
                }
            }

            // Item Subtotals
            if (snapshot.itemSubtotals() != null) {
                for (ItemSubtotal itemSub : snapshot.itemSubtotals()) {
                    String itemName = itemSub.itemName() != null ? itemSub.itemName() : "Unknown Item";
                    String categoryName = itemSub.category() != null ? itemSub.category() : "Other";
                    long qty = itemSub.quantity();
                    BigDecimal subAmount = itemSub.subtotal() != null ? itemSub.subtotal() : BigDecimal.ZERO;

                    itemSalesMap.compute(itemName, (key, existing) -> {
                        if (existing == null) {
                            return new MenuItemSalesPoint(key, categoryName, qty, subAmount);
                        } else {
                            existing.setQuantitySold(existing.getQuantitySold() + qty);
                            existing.setTotalSales(existing.getTotalSales().add(subAmount));
                            return existing;
                        }
                    });
                }
            }
        }

        dashboard.setTotalSales(totalSales);
        dashboard.setPaidBillCount((int) uniqueBillsCount);
        dashboard.setOrderCount(snapshots.size());

        if (uniqueBillsCount > 0) {
            dashboard.setAverageBill(
                    totalSales.divide(BigDecimal.valueOf(uniqueBillsCount), 2, RoundingMode.HALF_UP)
            );
        } else {
            dashboard.setAverageBill(BigDecimal.ZERO);
        }

        dashboard.setHourlySales(buildHourlySalesList(hourlySalesMap, hourlyBillCountMap));
        dashboard.setCategorySales(buildCategorySalesList(categorySalesMap));

        List<MenuItemSalesPoint> sortedItems = itemSalesMap.values().stream()
                .sorted((a, b) -> b.getTotalSales().compareTo(a.getTotalSales()))
                .collect(Collectors.toList());
        dashboard.setItemSales(sortedItems);

        return dashboard;
    }

    private List<HourlySalesPoint> defaultHourlySales() {
        List<HourlySalesPoint> points = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            points.add(new HourlySalesPoint(hour, hourLabel(hour), BigDecimal.ZERO, 0));
        }
        return points;
    }

    private List<HourlySalesPoint> buildHourlySalesList(
            Map<Integer, BigDecimal> salesMap,
            Map<Integer, Integer> countMap
    ) {
        List<HourlySalesPoint> points = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            BigDecimal sales = salesMap.getOrDefault(hour, BigDecimal.ZERO);
            int billCount = countMap.getOrDefault(hour, 0);
            points.add(new HourlySalesPoint(hour, hourLabel(hour), sales, billCount));
        }
        return points;
    }

    private List<CategorySalesPoint> buildCategorySalesList(Map<String, BigDecimal> categorySalesMap) {
        return categorySalesMap.entrySet().stream()
                .map(entry -> new CategorySalesPoint(entry.getKey(), entry.getValue()))
                .sorted((a, b) -> b.sales().compareTo(a.sales()))
                .collect(Collectors.toList());
    }

    private String hourLabel(int hour) {
        if (hour == 0) return "12 AM";
        if (hour < 12) return hour + " AM";
        if (hour == 12) return "12 PM";
        return (hour - 12) + " PM";
    }
}