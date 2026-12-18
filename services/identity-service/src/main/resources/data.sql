-- Seed users for local development (schema wms_identity).
-- Runs on every startup after Hibernate creates the schema (ddl-auto: create).
-- Ids are fixed: the Purchasing and Inventory seeds store them in purchase_orders.received_by_id / stock_movements.performed_by.
-- Passwords are BCrypt hashes of the username: login with admin / admin or staff / staff.
-- ADMIN writes master data; STAFF can only read it and run the purchase order flow.
INSERT INTO users (id, username, email, password, role, created_at, updated_at) VALUES
    ('e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'admin', 'admin@example.com',
     '$2a$10$I9Z5kT14idFN9DUvRxu5f.kGwli1p4sWOB5PmY0P6KS3HrFqt8MBG', 'ADMIN', NOW(), NOW()),
    ('e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'staff', 'staff@example.com',
     '$2a$10$5WUCga7f9S1O9NW9wTfKku5wS9w2KNG8lBzinuZJSTOK94722oO7i', 'STAFF', NOW(), NOW());
