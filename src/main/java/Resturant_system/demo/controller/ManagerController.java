package Resturant_system.demo.controller;

import Resturant_system.demo.dto.*;
import Resturant_system.demo.service.ManagerAnalyticsService;
import Resturant_system.demo.service.ManagerCatalogService;
import Resturant_system.demo.service.ManagerService;
import Resturant_system.demo.service.MenuImageStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/manager")
public class ManagerController {

    private final ManagerService managerService;
    private final ManagerAnalyticsService analyticsService;
    private final ManagerCatalogService catalogService;
    private final MenuImageStorageService imageStorageService;

    public ManagerController(
            ManagerService managerService,
            ManagerAnalyticsService analyticsService,
            ManagerCatalogService catalogService,
            MenuImageStorageService imageStorageService
    ) {
        this.managerService = managerService;
        this.analyticsService = analyticsService;
        this.catalogService = catalogService;
        this.imageStorageService = imageStorageService;
    }

    @GetMapping("/summary")
    public Map<String, Object> getSummary(Authentication authentication) {
        return managerService.getSummary(authentication.getName());
    }

    @GetMapping("/analytics")
    public SalesPeriodAnalyticsResponse getAnalytics(
            @RequestParam(defaultValue = "TODAY") String period,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String month,
            Authentication authentication
    ) {
        try {
            LocalDate selectedDate = date == null || date.isBlank() ? null : LocalDate.parse(date);
            YearMonth selectedMonth = month == null || month.isBlank() ? null : YearMonth.parse(month);
            return analyticsService.getAnalytics(
                    managerService.getRestaurantId(authentication.getName()),
                    period,
                    selectedDate,
                    selectedMonth
            );
        } catch (DateTimeParseException | IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    @GetMapping("/sales/dashboard")
    public DailySalesDashboardResponse getDailySalesDashboard(
            @RequestParam(required = false) String date,
            Authentication authentication
    ) {
        LocalDate selected = date == null || date.isBlank() ? LocalDate.now() : LocalDate.parse(date);
        return managerService.getDailySalesDashboard(authentication.getName(), selected);
    }

    @GetMapping({"/payments", "/paid-orders"})
    public List<PaymentHistoryResponse> getPayments(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            Authentication authentication
    ) {
        DateRange range = dateRange(from, to);
        return managerService.getPayments(authentication.getName(), range.start(), range.end());
    }

    @GetMapping("/staff")
    public List<StaffStatusResponse> getStaff(Authentication authentication) {
        return managerService.getStaff(authentication.getName());
    }

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffStatusResponse createStaff(
            @RequestBody CreateStaffRequest request,
            Authentication authentication
    ) {
        return managerService.createStaff(authentication.getName(), request);
    }


    @PutMapping("/staff/{id}")
    public StaffStatusResponse updateStaff(
            @PathVariable Long id,
            @RequestBody UpdateStaffRequest request,
            Authentication authentication
    ) {
        return managerService.updateStaff(authentication.getName(), id, request);
    }

    @PutMapping("/staff/{id}/active")
    public StaffStatusResponse setStaffActive(
            @PathVariable Long id,
            @RequestBody ActiveRequest request,
            Authentication authentication
    ) {
        if (request == null || request.active() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active value is required.");
        }
        return managerService.setStaffActive(authentication.getName(), id, request.active());
    }

    @DeleteMapping("/staff/{id}")
    public StaffStatusResponse deleteStaff(@PathVariable Long id, Authentication authentication) {
        return managerService.deleteStaff(authentication.getName(), id);
    }

    @GetMapping({"/performance/waiters", "/waiter-performance"})
    public List<WaiterPerformanceResponse> getWaiterPerformance(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            Authentication authentication
    ) {
        DateRange range = dateRange(from, to);
        return managerService.getWaiterPerformance(authentication.getName(), range.start(), range.end());
    }

    @GetMapping("/performance/kitchen")
    public List<KitchenPerformanceResponse> getKitchenPerformance(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            Authentication authentication
    ) {
        DateRange range = dateRange(from, to);
        return managerService.getKitchenPerformance(authentication.getName(), range.start(), range.end());
    }

    @GetMapping("/categories")
    public List<CategoryResponse> getCategories() {
        return catalogService.getCategories();
    }

    @GetMapping("/menu-items")
    public List<ManagerMenuItemResponse> getMenuItems() {
        return catalogService.getMenuItems();
    }

    @PostMapping("/menu-items")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagerMenuItemResponse createMenuItem(@RequestBody ManagerMenuItemRequest request) {
        return catalogService.createMenuItem(request);
    }

    @PutMapping("/menu-items/{id}")
    public ManagerMenuItemResponse updateMenuItem(
            @PathVariable Long id,
            @RequestBody ManagerMenuItemRequest request
    ) {
        return catalogService.updateMenuItem(id, request);
    }

    @PutMapping("/menu-items/{id}/availability")
    public ManagerMenuItemResponse setMenuAvailability(
            @PathVariable Long id,
            @RequestBody AvailableRequest request
    ) {
        if (request == null || request.available() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Availability value is required.");
        }
        return catalogService.setMenuAvailability(id, request.available());
    }

    @DeleteMapping("/menu-items/{id}")
    public ManagerMenuItemResponse deleteMenuItem(@PathVariable Long id) {
        return catalogService.deleteMenuItem(id);
    }

    @PostMapping(value = "/menu-images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> uploadMenuImage(@RequestParam("file") MultipartFile file) {
        return Map.of("imageUrl", imageStorageService.store(file));
    }

    @GetMapping("/tables")
    public List<ManagerTableResponse> getTables(Authentication authentication) {
        return catalogService.getTables(authentication.getName());
    }

    @PostMapping("/tables")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagerTableResponse createTable(
            @RequestBody ManagerTableRequest request,
            Authentication authentication
    ) {
        return catalogService.createTable(authentication.getName(), request);
    }

    @PutMapping("/tables/{id}")
    public ManagerTableResponse updateTable(
            @PathVariable Long id,
            @RequestBody ManagerTableRequest request,
            Authentication authentication
    ) {
        return catalogService.updateTable(authentication.getName(), id, request);
    }

    @PutMapping("/tables/{id}/active")
    public ManagerTableResponse setTableActive(
            @PathVariable Long id,
            @RequestBody ActiveRequest request,
            Authentication authentication
    ) {
        if (request == null || request.active() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active value is required.");
        }
        return catalogService.setTableActive(authentication.getName(), id, request.active());
    }

    @DeleteMapping("/tables/{id}")
    public ManagerTableResponse hideTable(@PathVariable Long id, Authentication authentication) {
        return catalogService.hideTable(authentication.getName(), id);
    }

    @GetMapping("/reports/daily")
    public Map<String, Object> getDailySales(
            @RequestParam(required = false) String date,
            Authentication authentication
    ) {
        LocalDate selected = date == null || date.isBlank() ? LocalDate.now() : LocalDate.parse(date);
        return managerService.getSalesReport(
                authentication.getName(),
                selected.atStartOfDay(),
                selected.plusDays(1).atStartOfDay(),
                "DAILY"
        );
    }

    @GetMapping("/reports/monthly")
    public Map<String, Object> getMonthlySales(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            Authentication authentication
    ) {
        LocalDate today = LocalDate.now();
        LocalDate start = LocalDate.of(
                year == null ? today.getYear() : year,
                month == null ? today.getMonthValue() : month,
                1
        );
        return managerService.getSalesReport(
                authentication.getName(),
                start.atStartOfDay(),
                start.plusMonths(1).atStartOfDay(),
                "MONTHLY"
        );
    }

    @GetMapping("/reports/yearly")
    public Map<String, Object> getYearlySales(
            @RequestParam(required = false) Integer year,
            Authentication authentication
    ) {
        int selectedYear = year == null ? LocalDate.now().getYear() : year;
        LocalDate start = LocalDate.of(selectedYear, 1, 1);
        return managerService.getSalesReport(
                authentication.getName(),
                start.atStartOfDay(),
                start.plusYears(1).atStartOfDay(),
                "YEARLY"
        );
    }

    private DateRange dateRange(String from, String to) {
        LocalDate fromDate = from == null || from.isBlank() ? LocalDate.now().minusDays(30) : LocalDate.parse(from);
        LocalDate toDate = to == null || to.isBlank() ? LocalDate.now() : LocalDate.parse(to);
        return new DateRange(fromDate.atStartOfDay(), toDate.plusDays(1).atStartOfDay());
    }

    private record DateRange(LocalDateTime start, LocalDateTime end) {
    }
}
