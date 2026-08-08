# Dining Verse - Railway Deployment

This project is root-ready for Railway. No Dockerfile is required.

## Repository root

After extracting the final ZIP, put these files directly at the root of the GitHub repository:

- `pom.xml`
- `mvnw`
- `mvnw.cmd`
- `railway.toml`
- `src/`

Do not put all of them inside another `dining-verse-*` folder in GitHub.

## Railway services

Create one Railway project containing both:

1. the Dining Verse GitHub/Spring Boot service
2. one PostgreSQL service

In the **Dining Verse application service -> Variables**, add:

```text
PGHOST=${{Postgres.PGHOST}}
PGPORT=${{Postgres.PGPORT}}
PGDATABASE=${{Postgres.PGDATABASE}}
PGUSER=${{Postgres.PGUSER}}
PGPASSWORD=${{Postgres.PGPASSWORD}}
SESSION_COOKIE_SECURE=true
```

Replace `Postgres` with the exact name of the PostgreSQL service when it is named differently.

## Persistent menu images

The app can store manager-uploaded menu photos in a Railway Volume.

Recommended setup:

- Add a Volume to the Dining Verse service.
- Mount it at `/data`.
- Add this application variable:

```text
MENU_UPLOAD_DIRECTORY=/data/menu-images
```

## Build, start and health check

`railway.toml` already contains the project commands:

```text
Build: bash ./mvnw -B clean package -DskipTests
Start: java -jar target/demo-0.0.1-SNAPSHOT.jar
Health check: /health
```

Leave Railway Root Directory empty when `pom.xml` is at the GitHub repository root.

## Demo accounts

```text
Owner:   owner1   / owner123
Manager: manager1 / manager123
Waiter:  waiter1  / waiter123
Kitchen: kitchen1 / kitchen123
Cashier: cashier1 / cashier123
```

The default users belong to the Main Restaurant. The Owner is group-wide and is not assigned to only one restaurant.

## New multi-restaurant feature

The Owner portal can:

- add restaurants/branches
- optionally create the branch's first manager account
- enable or disable a restaurant without deleting its history
- compare sales across restaurants
- open a sales report for one restaurant
- review average customer waiting time and late orders

A newly created restaurant receives 12 default tables. Its menu currently uses the shared Dining Verse menu catalog.

## Preparation-time feature

Managers can set a preparation time (1-240 minutes) for each dish. When an order is sent:

- the estimated order preparation time is the longest dish preparation time in the ticket
- an expected-ready timestamp is stored
- waiter and kitchen UIs show customer waiting time, expected-ready time, remaining time, and late status
- the Owner report can compare average customer waiting time and late orders

## Existing database note

For the cleanest first deployment of the multi-restaurant version, use a fresh Railway PostgreSQL database. Hibernate `update` creates the new restaurant and ETA columns, but an older database can retain legacy constraints from the previous single-restaurant schema.

## Security note

This is still a university/demo project. Change demo passwords before a public demonstration that accepts real data. CSRF is currently disabled, so additional security work is required before real commercial use.
