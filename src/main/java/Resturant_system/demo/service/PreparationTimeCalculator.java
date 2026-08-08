package Resturant_system.demo.service;

import java.util.Collection;

public final class PreparationTimeCalculator {

    private PreparationTimeCalculator() {
    }

    public static int estimateMinutes(Collection<Integer> preparationMinutes) {
        if (preparationMinutes == null || preparationMinutes.isEmpty()) {
            return 0;
        }
        return preparationMinutes.stream()
                .filter(value -> value != null && value > 0)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
    }
}
