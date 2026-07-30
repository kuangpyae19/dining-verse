# Restaurant Operations and Performance Dashboard Design

## Goal

Repair the waiter-to-kitchen/cashier order flow and add consistent staff profiles, menu categories, grouped table billing, and a manager dashboard for sales, staff status, and waiter/kitchen performance.

## Architecture

The application remains a Spring Boot MVC/JPA application with PostgreSQL and static HTML/CSS/JavaScript dashboards. Controllers return explicit DTO-style maps/records created inside transactional services so lazy JPA relationships are fully initialized before JSON serialization. Permanent order and payment records are the source of truth for performance and sales reporting.

## Order Flow

1. A waiter selects an AVAILABLE or OCCUPIED table and submits a new order.
2. The order is persisted as NEW and UNPAID, and the table becomes OCCUPIED.
3. Kitchen GET requests return NEW and PREPARING orders.
4. When a kitchen user changes an order to READY, the order stores `preparedBy` and `readyAt`; this awards one kitchen point.
5. A waiter may mark a READY order SERVED.
6. Cashier GET requests return all UNPAID orders. Orders are grouped by table in the UI.
7. Cashier payment for a table marks every unpaid order for that table PAID and creates one payment record per included order, all sharing a batch identifier.
8. The table becomes AVAILABLE after all its unpaid orders are paid.

## Performance Rules

- Waiter points: one point for every successfully created order, regardless of later payment or service status.
- Kitchen points: one point for every order first changed to READY. Repeating READY does not create another point.
- Manager tables show points and supporting totals for a selected date range.

## Staff Presence

`AppUser.lastSeenAt` is updated through `/api/auth/heartbeat` and relevant authenticated API actions. A staff member is ONLINE when the last activity is within two minutes; otherwise OFFLINE. Account permission remains represented separately by `active`.

## Profiles

Every role dashboard contains a clickable profile menu showing full name, username, role, account status, connection/presence status, and a logout button. `/api/auth/me` supplies authoritative profile data; session storage is only a UI fallback.

## Waiter UI

- Table cards show table number and status only; capacity is removed.
- Active reservations show customer name, reservation time, and guest count.
- Category tabs use Main Dish, Drink, Dessert, and Light Dish.
- Menu item response includes category name.
- Cart supports quantity, removal, and kitchen notes before submission.

## Kitchen UI

- Receives NEW and PREPARING orders independently of cashier and reservation APIs.
- Status update includes the authenticated kitchen employee.
- Profile menu and logout are retained and enriched with account/presence status.

## Cashier UI

- Table, order, and reservation requests load independently so one API failure does not block the dashboard.
- Unpaid orders are grouped by table for display and payment.
- Existing reservation workflow remains unchanged.

## Manager UI

A responsive dark olive/gold dashboard provides:

- Current-day sales summary and paid bill count.
- Paid bill history.
- Date-range waiter performance table.
- Date-range kitchen performance table.
- Staff information table with role, account status, presence, and last seen time.
- Daily, monthly, and yearly report controls.

## Error Handling

API errors return Spring `ResponseStatusException` messages. Frontends use independent request handling and show endpoint-specific errors rather than remaining on a loading state.

## Verification

- Maven compile/test when dependencies are available.
- Static Java consistency checks for endpoint uniqueness and entity mappings.
- JavaScript syntax checks with Node.
- Manual endpoint workflow checklist for waiter order creation, kitchen READY transition, grouped cashier payment, and manager reporting.
