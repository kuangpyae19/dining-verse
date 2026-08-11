package Resturant_system.demo.service;

public final class DeletionPolicy {

    private DeletionPolicy() {
    }

    public static boolean canDeleteStaff(
            boolean hasWaiterOrders,
            boolean hasPreparedOrders,
            boolean hasPayments,
            boolean hasReservations
    ) {
        return !hasWaiterOrders && !hasPreparedOrders && !hasPayments && !hasReservations;
    }

    public static boolean canDeleteMenu(boolean hasOrderHistory) {
        return !hasOrderHistory;
    }
}
