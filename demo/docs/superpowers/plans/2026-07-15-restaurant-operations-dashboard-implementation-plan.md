# Restaurant Operations and Performance Dashboard Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Repair order propagation and deliver profiles, grouped billing, menu categories, and manager sales/performance monitoring.

**Architecture:** Persist kitchen attribution and staff heartbeat in existing JPA entities, expose transaction-safe DTO responses through services, and keep each role dashboard as static HTML/CSS/JavaScript consuming role-specific JSON APIs. Orders and payments remain the auditable sources for performance and sales.

**Tech Stack:** Java 21, Spring Boot 4.1, Spring MVC, Spring Security sessions, Spring Data JPA, PostgreSQL, HTML/CSS/vanilla JavaScript.

## Global Constraints

- Preserve package name `Resturant_system.demo`.
- Preserve black/dark-olive/gold Dining Verse visual style.
- Waiter table cards must not show capacity.
- AVAILABLE and OCCUPIED tables accept new orders; actively RESERVED tables do not.
- Waiter earns one point per created order.
- Kitchen earns one point when an order first reaches READY.
- All dashboards must expose a clickable profile menu and logout.

---

### Task 1: Transaction-safe order and payment domain

**Files:**
- Modify: `src/main/java/Resturant_system/demo/entity/AppUser.java`
- Modify: `src/main/java/Resturant_system/demo/entity/CustomerOrder.java`
- Modify: `src/main/java/Resturant_system/demo/entity/Payment.java`
- Modify: `src/main/java/Resturant_system/demo/entity/MenuItem.java`
- Modify: `src/main/java/Resturant_system/demo/repository/OrderRepository.java`
- Modify: `src/main/java/Resturant_system/demo/repository/PaymentRepository.java`
- Modify: `src/main/java/Resturant_system/demo/repository/MenuItemRepository.java`

**Interfaces:**
- Produces `CustomerOrder.preparedBy`, `CustomerOrder.readyAt`, `AppUser.lastSeenAt`, payment getters/batch ID, and eager repository query methods needed by services.

- [x] Add last-seen state and methods to `AppUser`.
- [x] Add kitchen attribution and READY timestamp to `CustomerOrder`.
- [x] Add payment getters and batch identifier to `Payment`.
- [x] Add category getter to `MenuItem`.
- [x] Add entity-graph order queries by ID, table, payment status, and date range.
- [x] Add payment date-range query with required relationships.

### Task 2: Authentication profile and presence API

**Files:**
- Create: `src/main/java/Resturant_system/demo/dto/ProfileResponse.java`
- Create: `src/main/java/Resturant_system/demo/service/StaffPresenceService.java`
- Modify: `src/main/java/Resturant_system/demo/controller/AuthController.java`
- Modify: `src/main/java/Resturant_system/demo/config/SecurityConfig.java`

**Interfaces:**
- Produces `GET /api/auth/me`, `POST /api/auth/heartbeat`, and authoritative profile JSON.

- [x] Implement profile DTO and online calculation.
- [x] Update login and authenticated activity timestamps.
- [x] Expose profile and heartbeat endpoints.
- [x] Permit login while protecting profile, heartbeat, and logout.

### Task 3: Reliable waiter, kitchen, and cashier order APIs

**Files:**
- Create: `src/main/java/Resturant_system/demo/dto/MenuItemResponse.java`
- Create: `src/main/java/Resturant_system/demo/dto/OrderResponse.java`
- Create: `src/main/java/Resturant_system/demo/dto/OrderItemResponse.java`
- Create: `src/main/java/Resturant_system/demo/dto/TableBillResponse.java`
- Create: `src/main/java/Resturant_system/demo/dto/TablePaymentRequest.java`
- Modify: `src/main/java/Resturant_system/demo/service/OrderService.java`
- Modify: `src/main/java/Resturant_system/demo/controller/WaiterController.java`
- Modify: `src/main/java/Resturant_system/demo/controller/KitchenController.java`
- Modify: `src/main/java/Resturant_system/demo/controller/CashierController.java`

**Interfaces:**
- Produces transaction-safe order responses, category-aware menu, authenticated kitchen status updates, grouped table bills, and table-level payment.

- [x] Replace entity-returning order methods with DTO response methods inside transactions.
- [x] Make order creation return a complete persisted response.
- [x] Attribute first READY transition to authenticated kitchen user.
- [x] Return cashier orders grouped by table.
- [x] Add `POST /api/cashier/tables/{tableId}/pay` to pay all unpaid table orders atomically.
- [x] Preserve legacy single-order pay endpoint for compatibility.

### Task 4: Manager reporting service and APIs

**Files:**
- Create: `src/main/java/Resturant_system/demo/dto/KitchenPerformanceResponse.java`
- Create: `src/main/java/Resturant_system/demo/dto/StaffStatusResponse.java`
- Create: `src/main/java/Resturant_system/demo/service/ManagerService.java`
- Replace: `src/main/java/Resturant_system/demo/controller/ManagerController.java`

**Interfaces:**
- Produces summary, payments, staff, waiter performance, kitchen performance, and daily/monthly/yearly reports.

- [x] Calculate waiter points from order creation timestamps.
- [x] Calculate kitchen points from READY timestamps and `preparedBy`.
- [x] Calculate paid sales from payment records.
- [x] Return staff active/online/last-seen information.
- [x] Expose manager endpoints without lazy entity serialization.

### Task 5: Seed required menu categories

**Files:**
- Modify: `src/main/java/Resturant_system/demo/config/DataInitializer.java`
- Rename: `src/main/java/Resturant_system/demo/repository/CategoryRespository.java` to `CategoryRepository.java`

**Interfaces:**
- Produces Main Dish, Drink, Dessert, and Light Dish categories and sample items on an empty database.

- [x] Correct repository spelling and all imports.
- [x] Seed four required categories and representative items.

### Task 6: Waiter UI updates

**Files:**
- Modify: `src/main/resources/static/waiter.html`
- Modify: `src/main/resources/static/waiter.css`
- Modify: `src/main/resources/static/waiter.js`

**Interfaces:**
- Consumes auth profile, waiter tables/reservations/menu/orders APIs.

- [x] Replace fixed profile block with clickable profile menu.
- [x] Remove all capacity rendering.
- [x] Render category tabs from backend category names.
- [x] Keep independent table/reservation/order loading.
- [x] Send heartbeat and expose logout.

### Task 7: Kitchen and cashier UI integration

**Files:**
- Modify: `src/main/resources/static/kitchen.html`
- Modify: `src/main/resources/static/kitchen.css`
- Modify: `src/main/resources/static/kitchen.js`
- Modify: `src/main/resources/static/cashier.html`
- Modify: `src/main/resources/static/cashier.css`
- Modify: `src/main/resources/static/cashier.js`

**Interfaces:**
- Kitchen consumes authenticated status endpoint; cashier consumes grouped table bills and table payment endpoint.

- [x] Enrich both profile menus with account/presence status.
- [x] Add heartbeat and authoritative profile loading.
- [x] Update kitchen status requests without changing the visual workflow.
- [x] Load cashier tables, orders, and reservations independently.
- [x] Render grouped table bills and pay all table orders through one request.

### Task 8: Manager dashboard UI

**Files:**
- Replace: `src/main/resources/static/manager.html`
- Create: `src/main/resources/static/manager.css`
- Create: `src/main/resources/static/manager.js`

**Interfaces:**
- Consumes manager summary, payments, staff, waiter performance, kitchen performance, and reports.

- [x] Build responsive dashboard shell and clickable profile menu.
- [x] Render KPI cards and paid bill history.
- [x] Render separate waiter and kitchen performance tables.
- [x] Render staff information/presence table.
- [x] Add report/date controls, refresh, heartbeat, and logout.

### Task 9: Verification and corrected archive

**Files:**
- Test: `src/test/java/Resturant_system/demo/DemoApplicationTests.java`
- Create: `docs/VERIFICATION.md`

**Interfaces:**
- Produces a clean corrected project ZIP.

- [x] Run JavaScript syntax checks for all dashboard scripts.
- [x] Run Maven tests when dependency resolution is available; otherwise document the environment limitation and perform static Java checks.
- [x] Search for duplicate endpoint mappings and stale misspelled repository references.
- [x] Remove generated `target` from the deliverable.
- [x] Create `/mnt/data/demo-corrected.zip`.
