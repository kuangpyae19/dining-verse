package Resturant_system.demo;

import Resturant_system.demo.entity.Role;
import Resturant_system.demo.service.ManagerStaffRolePolicy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ManagerStaffRolePolicyTest {

    @Test
    void managerCanCreateOnlyOperationalStaffRoles() {
        assertEquals(Role.WAITER, ManagerStaffRolePolicy.requireCreatable("WAITER"));
        assertEquals(Role.CASHIER, ManagerStaffRolePolicy.requireCreatable("CASHIER"));
        assertEquals(Role.KITCHEN, ManagerStaffRolePolicy.requireCreatable("KITCHEN"));
    }

    @Test
    void managerCanManageOnlyOperationalStaffRoles() {
        assertEquals(Role.WAITER, ManagerStaffRolePolicy.requireManageable(Role.WAITER));
        assertEquals(Role.CASHIER, ManagerStaffRolePolicy.requireManageable(Role.CASHIER));
        assertEquals(Role.KITCHEN, ManagerStaffRolePolicy.requireManageable(Role.KITCHEN));
        assertThrows(IllegalArgumentException.class, () -> ManagerStaffRolePolicy.requireManageable(Role.MANAGER));
        assertThrows(IllegalArgumentException.class, () -> ManagerStaffRolePolicy.requireManageable(Role.OWNER));
    }

    @Test
    void managerCannotCreateManagerOrOwnerAccounts() {
        assertThrows(IllegalArgumentException.class, () -> ManagerStaffRolePolicy.requireCreatable("MANAGER"));
        assertThrows(IllegalArgumentException.class, () -> ManagerStaffRolePolicy.requireCreatable("OWNER"));
    }
}
