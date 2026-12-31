-- MySQL 8. Stop identity-service before migrating. DDL commits implicitly.
-- Keep existing credentials, account IDs, lock status and ADMIN access.
ALTER TABLE wms_identity.users
    MODIFY COLUMN role ENUM('ADMIN','STAFF','MANAGER','PURCHASING_STAFF','WAREHOUSE_STAFF') NOT NULL;

UPDATE wms_identity.users SET role = 'WAREHOUSE_STAFF' WHERE role = 'STAFF';

ALTER TABLE wms_identity.users
    MODIFY COLUMN role ENUM('ADMIN','MANAGER','PURCHASING_STAFF','WAREHOUSE_STAFF') NOT NULL;
