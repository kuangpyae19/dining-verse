package Resturant_system.demo.dto;

import java.math.BigDecimal;

public record HourlySalesPoint(
        int hour,
        String label,
        BigDecimal sales,
        long billCount
) {
}
