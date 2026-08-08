package Resturant_system.demo.controller;

import Resturant_system.demo.dto.*;
import Resturant_system.demo.service.OrderService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cashier")
public class CashierController {

    private final OrderService orderService;

    public CashierController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/orders")
    public List<TableBillResponse> getUnpaidTableBills(Authentication authentication) {
        return orderService.getCashierTableBills(authentication.getName());
    }

    @PostMapping("/tables/{tableId}/pay")
    public TableBillResponse payTable(
            @PathVariable Long tableId,
            @RequestBody TablePaymentRequest request,
            Authentication authentication
    ) {
        return orderService.payTable(tableId, authentication.getName(), request);
    }

    @PostMapping("/orders/{id}/pay")
    public OrderResponse payOrder(
            @PathVariable Long id,
            @RequestBody PayOrderRequest request,
            Authentication authentication
    ) {
        return orderService.payOrder(id, authentication.getName(), request);
    }
}
