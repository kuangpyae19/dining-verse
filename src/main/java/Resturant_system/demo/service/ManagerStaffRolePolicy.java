package Resturant_system.demo.service;

import Resturant_system.demo.entity.Role;

import java.util.Locale;
import java.util.Set;

public final class ManagerStaffRolePolicy {

    private static final Set<Role> MANAGER_CREATABLE_ROLES = Set.of(
            Role.WAITER,
            Role.CASHIER,
            Role.KITCHEN
    );

    private ManagerStaffRolePolicy() {
    }

    public static Role requireManageable(Role role) {
        if (role == null || !MANAGER_CREATABLE_ROLES.contains(role)) {
            throw new IllegalArgumentException("Managers can manage only waiter, cashier and kitchen accounts.");
        }
        return role;
    }

    public static Role requireCreatable(String roleValue) {
        if (roleValue == null || roleValue.isBlank()) {
            throw new IllegalArgumentException("Staff role is required.");
        }

        final Role role;
        try {
            role = Role.valueOf(roleValue.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown staff role.");
        }

        if (!MANAGER_CREATABLE_ROLES.contains(role)) {
            throw new IllegalArgumentException("Managers can create only waiter, cashier and kitchen accounts.");
        }
        return role;
    }
}
