# New Features in This Version

## Light / Dark Mode
Every staff UI now has a Light Mode / Dark Mode button. The selected theme is saved in browser `localStorage` and is reused across login, Waiter, Kitchen, Cashier, Manager and Owner pages.

## Dish Preparation Minutes
Managers can set an estimated preparation time for each menu item. Waiters see the preparation estimate before sending an order, and the kitchen sees the estimate for every dish.

## Live Customer Waiting Time
Orders store `createdAt`, `estimatedPrepMinutes` and `estimatedReadyAt`. Waiter and Kitchen pages show live waiting time and clearly mark orders that are due soon or late.

## Owner Role
Default login:

```text
owner1 / owner123
```

The Owner has a separate portal and can add/disable restaurants, optionally create a manager for a new branch, compare all restaurant sales, and open an individual restaurant report.

## Multi-Restaurant Data Isolation
Waiter, Kitchen, Cashier and Manager operations are scoped to the user's assigned restaurant. The Owner can view group-wide data.

## Receipt Printing Preserved
The Cashier receipt print function remains available and continues to use the browser print dialog with the existing thermal-receipt styling.

## Manager Staff Account Creation

The Manager > Staff Management workspace now includes **+ Add Staff**.

Managers can create accounts only for:
- WAITER
- CASHIER
- KITCHEN

Each account requires a full name, unique username, initial password and role. The backend hashes the password with Spring Security's configured `PasswordEncoder` and automatically assigns the new account to the manager's restaurant. MANAGER and OWNER roles are blocked from the Manager endpoint.

Endpoint:
- `POST /api/manager/staff`

Example request:
```json
{
  "fullName": "New Waiter",
  "username": "waiter5",
  "password": "waiter123",
  "role": "WAITER"
}
```

## Safe Staff Edit / Disable / Delete
Manager > Staff Management now has actions for operational staff:
- Edit full name, username and role; password reset is optional during edit.
- Disable / Enable the account without deleting history.
- Delete permanently only when there is no linked waiter-order, kitchen-preparation, payment or reservation activity.
- MANAGER and OWNER rows are protected from Manager actions.
- A staff role cannot be changed after activity history exists because doing so would distort historical performance reports.

Endpoints:
- `PUT /api/manager/staff/{id}`
- `PUT /api/manager/staff/{id}/active`
- `DELETE /api/manager/staff/{id}`

## Menu Hide / Show / Delete
Manager > Menu Management now has separate Edit, Hide/Show and Delete controls.
- Hide/Show is reversible and preserves history.
- Delete permanently removes only a menu item that has never been used in an order.
- When order history exists, deletion is blocked and the Manager is instructed to hide the item instead.

Endpoint:
- `DELETE /api/manager/menu-items/{id}`

## Owner Restaurant Editing
Owner > Restaurants now includes Edit in addition to View Sales and Disable/Enable.
The Owner can edit:
- restaurant name
- branch code
- address
- phone

Branch codes remain unique. First-manager account fields are available only while creating a new restaurant.

Endpoint:
- `PUT /api/owner/restaurants/{id}`
