-- Use this only when upgrading an older Dining Verse database to the Owner / multi-restaurant version.
-- It is safe to run repeatedly for the named constraints below.

ALTER TABLE app_users
DROP CONSTRAINT IF EXISTS app_users_role_check;

ALTER TABLE app_users
ADD CONSTRAINT app_users_role_check
CHECK (role IN ('WAITER', 'CASHIER', 'KITCHEN', 'MANAGER', 'OWNER'));

-- Backfill legacy tables to MAIN before changing uniqueness.
UPDATE restaurant_tables
SET restaurant_id = (
    SELECT id FROM restaurants
    WHERE UPPER(branch_code) = 'MAIN'
    LIMIT 1
)
WHERE restaurant_id IS NULL;

ALTER TABLE restaurant_tables
DROP CONSTRAINT IF EXISTS uk_restaurant_table_number;

-- Drop the legacy generated UNIQUE(table_number) constraint when it exists in the older database.
DO $$
DECLARE
    constraint_name text;
BEGIN
    SELECT c.conname INTO constraint_name
    FROM pg_constraint c
    JOIN pg_class t ON t.oid = c.conrelid
    WHERE t.relname = 'restaurant_tables'
      AND c.contype = 'u'
      AND pg_get_constraintdef(c.oid) = 'UNIQUE (table_number)'
    LIMIT 1;

    IF constraint_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE restaurant_tables DROP CONSTRAINT %I', constraint_name);
    END IF;
END $$;

ALTER TABLE restaurant_tables
ADD CONSTRAINT uk_restaurant_table_number
UNIQUE (restaurant_id, table_number);
