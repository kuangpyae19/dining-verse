package Resturant_system.demo.dto;

import java.math.BigDecimal;

public record SalesTrendPoint(
        String key,
        String label,
        BigDecimal sales,
        long billCount
) {
}
