-- Seed users for local development (schema wms_identity).
-- Runs on every startup after Hibernate creates the schema (ddl-auto: create).
-- Ids are fixed: the Purchasing and Inventory seeds store them in purchase_orders.received_by_id / stock_movements.performed_by.
-- Passwords are BCrypt hashes. Logins: admin / 12345678, string / stringst (Swagger default values), staff / staff.
-- ADMIN writes master data; STAFF can only read it and run the purchase order flow.
INSERT INTO users (id, username, email, password, role, created_at, updated_at) VALUES
    ('e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'admin', 'admin@example.com',
     '$2a$10$rs15B3Ac5ODdkqfacNTsv.3XdHbZp9JFLp9zQeeji4lDHY8CAFNre', 'ADMIN', NOW(), NOW()),
    ('e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'staff', 'staff@example.com',
     '$2a$10$5WUCga7f9S1O9NW9wTfKku5wS9w2KNG8lBzinuZJSTOK94722oO7i', 'STAFF', NOW(), NOW()),
    ('e3e3e3e3-e3e3-e3e3-e3e3-e3e3e3e3e3e3', 'string', 'string@example.com',
     '$2a$10$ZLvKr2rlBBToSyT6sVM6auhAKFR7Q1GJx0HZD8gnN29M83kY1t0ka', 'ADMIN', NOW(), NOW());
