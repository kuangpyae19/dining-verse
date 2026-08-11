package Resturant_system.demo.controller;

import Resturant_system.demo.dto.*;
import Resturant_system.demo.service.OwnerService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/owner")
public class OwnerController {

    private final OwnerService ownerService;

    public OwnerController(OwnerService ownerService) {
        this.ownerService = ownerService;
    }

    @GetMapping("/restaurants")
    public List<RestaurantResponse> restaurants() {
        return ownerService.getRestaurants();
    }

    @PostMapping("/restaurants")
    @ResponseStatus(HttpStatus.CREATED)
    public RestaurantResponse createRestaurant(@RequestBody CreateRestaurantRequest request) {
        return ownerService.createRestaurant(request);
    }

    @PutMapping("/restaurants/{id}")
    public RestaurantResponse updateRestaurant(
            @PathVariable Long id,
            @RequestBody UpdateRestaurantRequest request
    ) {
        return ownerService.updateRestaurant(id, request);
    }

    @PutMapping("/restaurants/{id}/active")
    public RestaurantResponse setActive(@PathVariable Long id, @RequestBody Map<String, Boolean> request) {
        Boolean active = request == null ? null : request.get("active");
        if (active == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active value is required.");
        return ownerService.setRestaurantActive(id, active);
    }

    @GetMapping("/overview")
    public OwnerOverviewResponse overview(@RequestParam(defaultValue = "TODAY") String period) {
        return ownerService.getOverview(period);
    }

    @GetMapping("/restaurants/{id}/sales")
    public RestaurantSalesResponse restaurantSales(
            @PathVariable Long id,
            @RequestParam(defaultValue = "TODAY") String period
    ) {
        return ownerService.getRestaurantSales(id, period);
    }
}
