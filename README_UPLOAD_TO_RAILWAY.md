# Dining Verse — Railway Upload Steps

This folder is already flattened for Railway. The same folder that contains this file also contains `pom.xml`, `mvnw`, `railway.toml`, and `src`.

## 1. GitHub

1. Extract the ZIP into a new folder.
2. In GitHub Desktop, use **File → Add Local Repository** and select this exact folder.
3. Commit all files and click **Push origin**.
4. On GitHub, the first repository page must directly show `pom.xml`, `mvnw`, `railway.toml`, and `src`. There must not be another project folder around them.

## 2. Railway application service

1. Create a Railway project from the GitHub repository.
2. Leave **Root Directory** empty because the project files are at the repository root.
3. Add PostgreSQL to the same Railway project.
4. In the Dining Verse service, add these variables:

```text
PGHOST=${{Postgres.PGHOST}}
PGPORT=${{Postgres.PGPORT}}
PGDATABASE=${{Postgres.PGDATABASE}}
PGUSER=${{Postgres.PGUSER}}
PGPASSWORD=${{Postgres.PGPASSWORD}}
SESSION_COOKIE_SECURE=true
```

Use the exact database service name instead of `Postgres` when it is different.

## 3. Uploaded menu images

Attach a Railway Volume to the Dining Verse service with mount path:

```text
/data
```

Add this Dining Verse service variable:

```text
MENU_UPLOAD_DIRECTORY=/data/menu-images
```

## 4. Receipt printer

The cashier page uses the browser's native print dialog. Select the thermal printer, choose 80 mm receipt paper, set margins to none/minimum, and disable browser headers and footers.

## 5. Included Railway configuration

The included `railway.toml` builds with Maven, starts the Spring Boot JAR, and checks `/health` for HTTP 200.
