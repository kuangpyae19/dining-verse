# Manager UI and Catalog Guide

## Manager navigation

The manager page is divided into these independent workspaces:

1. Overview
2. Sales Analytics
3. Staff Performance
4. Menu Management
5. Table Management
6. Payment History
7. Staff Management

Use the left sidebar on desktop. On phones, use the menu button or bottom navigation.

## Sales periods

The Sales Analytics and Staff Performance pages support:

- Today
- Yesterday
- Day: choose one calendar date
- Week: choose any date; the report uses Monday through Sunday
- Month: choose a year and month

Peak Sales and Distribution uses hourly points for a single day and daily points for a week or month. Sales by Menu Category and Top Selling Menu Items use the same selected period.

## Add or edit a menu item

1. Log in as manager.
2. Open **Menu Management**.
3. Click **Add Menu Item** or **Edit**.
4. Enter name, price, description, category and availability.
5. Choose a JPG, JPEG, PNG or WEBP image up to 5 MB, or enter an existing image URL.
6. Save.

Uploaded images are stored at:

```text
uploads/menu-images/
```

The database stores a URL beginning with:

```text
/uploads/menu-images/
```

Waiter pages request the menu every 10 seconds, so changes appear without restarting Spring Boot.

### Hide instead of delete

Choosing **Hide** changes `menu_item.available` to `false`. The item disappears from the waiter menu but remains connected to previous orders and reports. Choosing **Restore** makes it available again.

## Add or edit a restaurant table

1. Open **Table Management**.
2. Click **Add Table** or **Edit**.
3. Enter the table number and capacity.
4. Save.

Active tables appear in waiter and cashier floor plans. Disabled tables remain in PostgreSQL for historical order and payment records.

A table cannot be disabled while it is occupied or has a booked reservation.

## Data initializer behavior

`DataInitializer.java` now creates only missing default tables and menu items. It does not overwrite manager-edited names, prices, categories, images, capacity, availability or active status on application restart.

## Database migration

On the first start, Hibernate adds the nullable `active` column to `restaurant_tables`. Existing null values are treated as active. Back up PostgreSQL before starting the modified project.
