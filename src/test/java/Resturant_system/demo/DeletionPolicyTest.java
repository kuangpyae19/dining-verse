package Resturant_system.demo;

import Resturant_system.demo.service.DeletionPolicy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeletionPolicyTest {
    @Test
    void staffCanBeDeletedOnlyWithoutHistory() {
        assertTrue(DeletionPolicy.canDeleteStaff(false, false, false, false));
        assertFalse(DeletionPolicy.canDeleteStaff(true, false, false, false));
        assertFalse(DeletionPolicy.canDeleteStaff(false, true, false, false));
        assertFalse(DeletionPolicy.canDeleteStaff(false, false, true, false));
        assertFalse(DeletionPolicy.canDeleteStaff(false, false, false, true));
    }

    @Test
    void menuCanBeDeletedOnlyWithoutOrderHistory() {
        assertTrue(DeletionPolicy.canDeleteMenu(false));
        assertFalse(DeletionPolicy.canDeleteMenu(true));
    }
}
