# Editing Tables, Menu Items, and Menu Photos

This project now seeds tables and menu items individually. Missing records are inserted when Spring Boot starts, even when the database already contains older records.

## 1. Add another restaurant table

Open:

`src/main/java/Resturant_system/demo/config/DataInitializer.java`

Find the existing table lines:

```java
ensureTable(tableRepository, "T-11", 4);
ensureTable(tableRepository, "T-12", 4);
```

Add another line underneath:

```java
ensureTable(tableRepository, "T-13", 6);
```

The first value is the table number. The second value is the capacity stored in the database. Capacity is not displayed in the waiter UI.

Restart Spring Boot. The new table is inserted only when a table with that table number does not already exist.

### Edit a table number already used in orders

Do not delete a table that is connected to old orders. Rename it in PostgreSQL instead:

```sql
UPDATE restaurant_tables
SET table_number = 'T-13'
WHERE table_number = 'T-12';
```

## 2. Add a menu photo

Copy the image file into:

`src/main/resources/static/menu-images/`

Example file:

`src/main/resources/static/menu-images/mango-juice.jpg`

Use a short lowercase filename without spaces. The web path becomes:

```text
/menu-images/mango-juice.jpg
```

The included chocolate-cake photo is stored at:

`src/main/resources/static/menu-images/chocolate-cake.jpg`

## 3. Add another menu item

Open:

`src/main/java/Resturant_system/demo/config/DataInitializer.java`

Choose one of the existing categories:

- `mainDish`
- `drink`
- `dessert`
- `lightDish`

Add a complete line such as:

```java
upsertMenuItem(
        menuItemRepository,
        "Mango Juice",
        "Fresh mango juice",
        "2300",
        drink,
        "/menu-images/mango-juice.jpg"
);
```

The values are:

1. Menu item name
2. Description
3. Price in MMK
4. Category variable
5. Image URL

Restart Spring Boot. A new database row is created when the menu item name does not already exist.

## 4. Edit an existing menu item

Keep the same menu item name and edit its description, price, category, or image URL in the existing `upsertMenuItem(...)` line.

Example:

```java
upsertMenuItem(
        menuItemRepository,
        "Chocolate Cake",
        "Rich chocolate cake with dark chocolate glaze",
        "3000",
        dessert,
        "/menu-images/chocolate-cake.jpg"
);
```

Restart Spring Boot. The existing row is updated because the name is unchanged.

### Rename an existing menu item

Because the initializer identifies menu items by name, changing only the Java name creates a second row. Rename the current row in PostgreSQL first:

```sql
UPDATE menu_item
SET name = 'Dark Chocolate Cake'
WHERE name = 'Chocolate Cake';
```

Then use the new name in `DataInitializer.java`.

## 5. Change a menu image later

You can either replace the image file while keeping the same filename, or change the image URL in `DataInitializer.java`.

After replacing an image, restart Spring Boot and hard-refresh the browser:

```text
Ctrl + F5
```

## 6. Manager sales charts

The manager dashboard reads daily chart data from:

```text
GET /api/manager/sales/dashboard?date=YYYY-MM-DD
```

The line chart shows paid sales grouped by hour. The pie chart shows paid sales distributed across Main Dish, Drink, Dessert, Light Dish, and Other.

Only completed payments are counted as sales.
