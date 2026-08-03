package Resturant_system.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class DailySalesDashboardResponse {

    private LocalDate date;
    private BigDecimal totalSales;
    private int paidBillCount;
    private BigDecimal averageBill;
    private int orderCount;
    private List<HourlySalesPoint> hourlySales;
    private List<CategorySalesPoint> categorySales;
    private List<MenuItemSalesPoint> itemSales;

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }

    public void setTotalSales(BigDecimal totalSales) {
        this.totalSales = totalSales;
    }

    public int getPaidBillCount() {
        return paidBillCount;
    }

    public void setPaidBillCount(int paidBillCount) {
        this.paidBillCount = paidBillCount;
    }

    public BigDecimal getAverageBill() {
        return averageBill;
    }

    public void setAverageBill(BigDecimal averageBill) {
        this.averageBill = averageBill;
    }

    public int getOrderCount() {
        return orderCount;
    }

    public void setOrderCount(int orderCount) {
        this.orderCount = orderCount;
    }

    public List<HourlySalesPoint> getHourlySales() {
        return hourlySales;
    }

    public void setHourlySales(List<HourlySalesPoint> hourlySales) {
        this.hourlySales = hourlySales;
    }

    public List<CategorySalesPoint> getCategorySales() {
        return categorySales;
    }

    public void setCategorySales(List<CategorySalesPoint> categorySales) {
        this.categorySales = categorySales;
    }

    public List<MenuItemSalesPoint> getItemSales() {
        return itemSales;
    }

    public void setItemSales(List<MenuItemSalesPoint> itemSales) {
        this.itemSales = itemSales;
    }
}