# Manager Workspaces and Catalog Management Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build separate manager workspaces, multi-period analytics, menu CRUD with image upload, and table CRUD with soft deletion.

**Architecture:** REST controllers delegate catalog mutations to a focused manager catalog service and analytics to a period analytics service. Existing PostgreSQL entities remain the source of truth; soft deletion preserves order history. The vanilla JavaScript manager dashboard renders one workspace at a time and polls current data.

**Tech Stack:** Java 21, Spring Boot 4.1, Spring MVC, Spring Data JPA, PostgreSQL, HTML, CSS, vanilla JavaScript, SVG charts.

## Global Constraints

- Keep package name `Resturant_system.demo`.
- Count only completed payments as sales.
- Week begins Monday.
- Hide menu items and tables instead of deleting historical records.
- Waiter and cashier must see manager changes through their existing APIs.

---

### Task 1: Period analytics

**Files:**
- Create analytics DTOs and `SalesPeriodResolver`.
- Create `ManagerAnalyticsService`.
- Modify `ManagerController`.
- Test date-range resolution and aggregation.

- [ ] Add failing period resolver tests.
- [ ] Implement Today, Yesterday, Day, Week, and Month ranges.
- [ ] Aggregate trend, categories, top items, totals, and bill count.
- [ ] Expose `GET /api/manager/analytics`.

### Task 2: Menu and table management

**Files:**
- Modify `RestaurantTable`, repositories, waiter/cashier table controllers, and `DataInitializer`.
- Create catalog DTOs, `ManagerCatalogService`, image storage service, and upload resource config.
- Modify `ManagerController`.

- [ ] Add soft-active table behavior.
- [ ] Add menu CRUD and image upload.
- [ ] Add table CRUD and safe disable rules.
- [ ] Ensure initializer never overwrites manager changes.

### Task 3: Manager UI workspaces

**Files:**
- Replace `manager.html`, `manager.css`, and `manager.js`.
- Modify `waiter.js` menu polling.

- [ ] Add fixed sidebar and mobile navigation.
- [ ] Add period filters and charts.
- [ ] Add performance tabs.
- [ ] Add menu and table management dialogs.
- [ ] Add payment and staff workspaces.

### Task 4: Verification and packaging

- [ ] Run JavaScript syntax checks.
- [ ] Run Java source consistency checks with local stubs.
- [ ] Check HTML IDs and image references.
- [ ] Run archive integrity test.
