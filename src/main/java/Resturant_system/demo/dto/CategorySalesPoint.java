package Resturant_system.demo.dto;

import java.math.BigDecimal;

public record CategorySalesPoint(
        String category,
        BigDecimal sales
) {
}
