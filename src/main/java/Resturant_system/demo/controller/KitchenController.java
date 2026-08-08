package Resturant_system.demo.controller;

import Resturant_system.demo.dto.OrderResponse;
import Resturant_system.demo.entity.OrderStatus;
import Resturant_system.demo.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/kitchen")
public class KitchenController {

    private final OrderService orderService;

    public KitchenController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/orders")
    public List<OrderResponse> getOrders(Authentication authentication) {
        return orderService.getKitchenOrderResponses(authentication.getName());
    }

    @PutMapping("/orders/{id}/status")
    public OrderResponse updateOrderStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request,
            Authentication authentication
    ) {
        String value = request.get("status");
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order status is required.");
        }

        OrderStatus status;
        try {
            status = OrderStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid order status: " + value);
        }

        return orderService.updateKitchenStatus(id, status, authentication.getName());
    }
}
