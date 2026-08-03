# Railway Deployment Guide

This project is prepared for Railway's Railpack builder. No Dockerfile is required.

## 1. GitHub repository structure

The repository root must directly contain:

- `pom.xml`
- `mvnw`
- `mvnw.cmd`
- `railway.toml`
- `src/`

Do not commit the ZIP itself as the application. Extract it, create the repository in the extracted folder, commit the files, and push them.

## 2. Create Railway services

1. Create a Railway project from the GitHub repository.
2. Add PostgreSQL inside the same Railway project.
3. Open the Dining Verse service and add:

```text
PGHOST=${{Postgres.PGHOST}}
PGPORT=${{Postgres.PGPORT}}
PGDATABASE=${{Postgres.PGDATABASE}}
PGUSER=${{Postgres.PGUSER}}
PGPASSWORD=${{Postgres.PGPASSWORD}}
SESSION_COOKIE_SECURE=true
```

Replace `Postgres` with the exact database service name when necessary.

## 3. Persistent menu images

Attach a Railway Volume to the Dining Verse service using this mount path:

```text
/data
```

Then add this Dining Verse variable:

```text
MENU_UPLOAD_DIRECTORY=/data/menu-images
```

## 4. Included deployment commands

The root `railway.toml` configures:

```text
Build: bash ./mvnw -B clean package -DskipTests
Start: java -jar target/demo-0.0.1-SNAPSHOT.jar
Health check: /health
Health timeout: 300 seconds
```

The application listens on Railway's injected `PORT` variable.

## 5. Public URL

After the deployment becomes active, open the Dining Verse service, go to Networking, and generate a Railway domain.

## 6. Receipt printer

The Cashier page uses the browser's print dialog. Select the receipt printer and use 80 mm paper. Set margins to none or minimum and turn off browser headers and footers.

## 7. Security note

This remains a university/demo system. Replace the default user passwords before sharing the website publicly. CSRF is currently disabled and should be implemented before using real customer or payment information.
