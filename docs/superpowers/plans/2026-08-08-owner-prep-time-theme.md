# Owner, Preparation Time, and Theme Extension Implementation Plan

**Goal:** Extend Dining Verse with light/dark mode on every UI, per-dish preparation minutes with live customer waiting/ETA tracking, and an OWNER portal that can create restaurant branches and view branch sales.

**Architecture:** Keep the current Spring Boot + PostgreSQL architecture. Add a Restaurant entity and assign operational users/tables/orders to a restaurant while keeping the menu shared across branches. Add preparation minutes to MenuItem and snapshot the estimated preparation/ready time on CustomerOrder. Add a shared theme.js and per-page light-theme overrides.

**Tech Stack:** Java 21, Spring Boot 4.1, Spring Security, Spring Data JPA, PostgreSQL, HTML/CSS/vanilla JavaScript.

## Global Constraints
- Preserve existing WAITER/CASHIER/KITCHEN/MANAGER workflows.
- OWNER is global and can access all restaurants.
- Managers/staff are limited to their assigned restaurant for operational and reporting data.
- Shared menu remains global across branches for this version.
- Order ETA uses the longest menu-item preparation time in the order.
- Existing rows with no restaurant are backfilled to the Main Restaurant by DataInitializer.
- Railway health check uses /health.
