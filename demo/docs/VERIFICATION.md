# Verification Report

## Completed checks

1. Java 21 source for entities, DTOs, repositories, services, manager controller, waiter/cashier table controllers and data initialization compiled successfully against local minimal Spring/JPA framework stubs.
2. `SalesPeriodResolver` passed a standalone smoke test for Monday-Sunday week resolution and leap-safe month boundaries.
3. All frontend JavaScript files passed `node --check`.
4. All HTML files passed duplicate-ID inspection.
5. Every literal manager `$("id")` JavaScript reference exists in `manager.html`.
6. Manager navigation is split into Overview, Sales Analytics, Staff Performance, Menu Management, Table Management, Payment History and Staff Management workspaces.
7. Today, Yesterday, Day, Week and Month controls are connected to `GET /api/manager/analytics`.
8. Menu management supports create, update, image upload, hide and restore.
9. Table management supports create, update, disable and restore. Occupied or booked tables cannot be disabled.
10. Waiter menu polling refreshes every 10 seconds so manager menu changes appear automatically.
11. Waiter and cashier table endpoints return active tables only.
12. The initializer creates missing defaults without overwriting manager changes.

## Maven limitation in this environment

A complete Maven build could not run because the Maven wrapper needs to download Maven and outbound shell networking is unavailable. Run on the development computer:

```powershell
cd "D:\Restaurant management and monitoring system\demo"
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

## First-run database change

Back up PostgreSQL first. With `spring.jpa.hibernate.ddl-auto=update`, Hibernate adds the `active` column to `restaurant_tables`. Existing rows with null `active` are treated as active until they are edited.
