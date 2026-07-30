# Railway Deployment Guide

This project is prepared for Railway's Railpack builder. No Dockerfile is required.

## 1. GitHub repository structure

The repository root must contain:

- `pom.xml`
- `mvnw`
- `mvnw.cmd`
- `railway.toml`
- `src/`

Do not upload only a ZIP file to GitHub. Commit the extracted project files.

## 2. Create Railway services

1. Create a new Railway project from this GitHub repository.
2. Add a PostgreSQL service in the same Railway project.
3. Open the Spring Boot service and add these variables, referencing the PostgreSQL service:

```text
PGHOST=${{Postgres.PGHOST}}
PGPORT=${{Postgres.PGPORT}}
PGDATABASE=${{Postgres.PGDATABASE}}
PGUSER=${{Postgres.PGUSER}}
PGPASSWORD=${{Postgres.PGPASSWORD}}
SESSION_COOKIE_SECURE=true
```

Use the exact PostgreSQL service name in the references. For example, replace `Postgres` with `PostgreSQL` when that is the service name.

The application already listens on Railway's `PORT` variable.

## 3. Persistent menu images

Manager-uploaded menu images are written to the relative folder:

```text
uploads/menu-images
```

Add a Railway Volume to the Spring Boot service and use this mount path:

```text
/app/uploads
```

Mounting at `/app/uploads` makes the existing relative upload path persistent across deployments.

## 4. Deploy

Push the project to GitHub. Railway will use `railway.toml` to run:

```text
Build: bash ./mvnw -B clean package -DskipTests
Start: java -jar target/demo-0.0.1-SNAPSHOT.jar
Health check: /
```

## 5. Generate a public URL

Open the Spring Boot service in Railway, go to Networking, and generate a domain.

## 6. First verification

After deployment:

1. Open the generated Railway URL.
2. Log in as Manager.
3. Add a table and then cancel another empty table form to verify Cancel closes without validation.
4. Add a menu item and then cancel another empty menu form to verify Cancel closes without validation.
5. Open Waiter, Kitchen, Cashier, and Manager in separate sessions and verify the polling updates.

## Important security notes

- Keep the GitHub repository private while demo credentials exist.
- Do not commit database passwords or Railway secrets.
- Replace demo passwords before public production use.
- The current school-project security configuration has CSRF disabled; re-enable and implement CSRF protection before using real customer or payment data.
