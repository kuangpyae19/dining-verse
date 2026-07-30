package Resturant_system.demo.controller;

import Resturant_system.demo.dto.CreateOrderRequest;
import Resturant_system.demo.dto.MenuItemResponse;
import Resturant_system.demo.dto.OrderResponse;
import Resturant_system.demo.service.OrderService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/waiter")
public class WaiterController {

    private final OrderService orderService;

    public WaiterController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/menu")
    public List<MenuItemResponse> getMenu() {
        return orderService.getAvailableMenu();
    }

    @PostMapping("/orders")
    public OrderResponse createOrder(
            @RequestBody CreateOrderRequest request,
            Authentication authentication
    ) {
        return orderService.createOrder(authentication.getName(), request);
    }

    @GetMapping("/my-orders")
    public List<OrderResponse> getMyOrders(Authentication authentication) {
        return orderService.getWaiterActiveOrderResponses(authentication.getName());
    }

    @PutMapping("/orders/{id}/served")
    public OrderResponse markServed(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return orderService.markOrderAsServed(id, authentication.getName());
    }
}
