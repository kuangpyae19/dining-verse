package Resturant_system.demo.dto;

import java.math.BigDecimal;

public class MenuItemSalesPoint {

    private String itemName;
    private String category;
    private long quantitySold;
    private BigDecimal totalSales;

    public MenuItemSalesPoint() {}

    public MenuItemSalesPoint(String itemName, String category, long quantitySold, BigDecimal totalSales) {
        this.itemName = itemName;
        this.category = category;
        this.quantitySold = quantitySold;
        this.totalSales = totalSales;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public long getQuantitySold() {
        return quantitySold;
    }

    public void setQuantitySold(long quantitySold) {
        this.quantitySold = quantitySold;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }

    public void setTotalSales(BigDecimal totalSales) {
        this.totalSales = totalSales;
    }
}