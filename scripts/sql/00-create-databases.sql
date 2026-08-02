-- Runs once, automatically, on first MySQL container start.
-- Only creates the databases and grants; every TABLE is created by Flyway inside each service.

CREATE DATABASE IF NOT EXISTS legacyloop_auth
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS legacyloop_core
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS legacyloop_payment
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- The application user created by MYSQL_USER/MYSQL_PASSWORD only owns its own schema by
-- default, so grant it the three service databases explicitly.
GRANT ALL PRIVILEGES ON legacyloop_auth.*    TO 'legacyloop'@'%';
GRANT ALL PRIVILEGES ON legacyloop_core.*    TO 'legacyloop'@'%';
GRANT ALL PRIVILEGES ON legacyloop_payment.* TO 'legacyloop'@'%';
FLUSH PRIVILEGES;
