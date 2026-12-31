-- Seed users for local development (schema wms_identity).
-- Runs on every startup after Hibernate creates the schema (ddl-auto: create).
-- Ids are fixed: the Purchasing and Inventory seeds store them in purchase_orders.received_by_id / stock_movements.performed_by.
-- Passwords are BCrypt hashes. Logins: admin / 12345678, string / stringst (Swagger default values), staff / staff.
-- lan and minh also use the password "staff". former is locked.
-- ADMIN writes master data; STAFF can only read it and run the purchase order flow.
INSERT INTO users (id, username, email, password, role, is_locked, created_at, updated_at) VALUES
    ('e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'admin', 'admin@example.com',
     '$2a$10$rs15B3Ac5ODdkqfacNTsv.3XdHbZp9JFLp9zQeeji4lDHY8CAFNre', 'ADMIN', FALSE, NOW(), NOW()),
    ('e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'staff', 'staff@example.com',
     '$2a$10$5WUCga7f9S1O9NW9wTfKku5wS9w2KNG8lBzinuZJSTOK94722oO7i', 'STAFF', FALSE, NOW(), NOW()),
    ('e3e3e3e3-e3e3-e3e3-e3e3-e3e3e3e3e3e3', 'string', 'string@example.com',
     '$2a$10$ZLvKr2rlBBToSyT6sVM6auhAKFR7Q1GJx0HZD8gnN29M83kY1t0ka', 'ADMIN', FALSE, NOW(), NOW()),
    ('e4e4e4e4-e4e4-e4e4-e4e4-e4e4e4e4e4e4', 'lan', 'lan@example.com',
     '$2a$10$5WUCga7f9S1O9NW9wTfKku5wS9w2KNG8lBzinuZJSTOK94722oO7i', 'STAFF', FALSE, NOW(), NOW()),
    ('e5e5e5e5-e5e5-e5e5-e5e5-e5e5e5e5e5e5', 'minh', 'minh@example.com',
     '$2a$10$5WUCga7f9S1O9NW9wTfKku5wS9w2KNG8lBzinuZJSTOK94722oO7i', 'STAFF', FALSE, NOW(), NOW()),
    ('e6e6e6e6-e6e6-e6e6-e6e6-e6e6e6e6e6e6', 'former', 'former@example.com',
     '$2a$10$5WUCga7f9S1O9NW9wTfKku5wS9w2KNG8lBzinuZJSTOK94722oO7i', 'STAFF', TRUE, NOW(), NOW());
