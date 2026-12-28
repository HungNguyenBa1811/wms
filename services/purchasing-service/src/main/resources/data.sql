-- Seed data for local development.
-- Runs on every startup after Hibernate creates the schema (ddl-auto: create wipes all tables first).
-- IDs are fixed so the Postman collection can reference them.
-- Audit columns (BaseEntity): created_at is required; created_by / updated_by hold a username, as JPA auditing would
-- write them (master data by admin, purchase orders by staff). Users have no created_by: they register without login.

-- Product ids refer to the fixed seed in catalog-service. No cross-schema foreign keys.
-- Users live in identity-service (schema wms_identity, its own data.sql). This schema only keeps a user's id
-- (purchase_orders.received_by_id) and username, copied from the JWT:
-- e1e1... = admin, e2e2... = staff, same ids as the identity seed.

INSERT INTO suppliers (id, name, phone, email, address, created_at, created_by, updated_at, updated_by) VALUES
    ('d1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1', 'ACME Supplies', '0900000001', 'acme@example.com', 'District 1, HCMC', NOW() - INTERVAL 30 DAY, 'admin', NOW() - INTERVAL 30 DAY, 'admin'),
    ('d2d2d2d2-d2d2-d2d2-d2d2-d2d2d2d2d2d2', 'Global Trading', '0900000002', 'global@example.com', 'Cau Giay, Ha Noi', NOW() - INTERVAL 30 DAY, 'admin', NOW() - INTERVAL 30 DAY, 'admin');

-- Purchase orders for testing list queries (N+1, paging, filters).
-- 12 POs, 8 RECEIVED (by admin and staff) + 4 PENDING, created 12 to 1 days ago so Postman-created POs stay newest.
-- Inventory and stock movements in inventory-service match the RECEIVED POs exactly, as if each had gone through /receive.
INSERT INTO purchase_orders (id, supplier_id, warehouse_id, status, created_at, received_at, received_by_id, received_by_username, created_by, updated_at, updated_by) VALUES
    ('f1f1f1f1-0000-0000-0000-000000000001', 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'RECEIVED', NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 11 DAY, 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'admin', 'staff', NOW() - INTERVAL 11 DAY, 'admin'),
    ('f1f1f1f1-0000-0000-0000-000000000002', 'd2d2d2d2-d2d2-d2d2-d2d2-d2d2d2d2d2d2', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'RECEIVED', NOW() - INTERVAL 11 DAY, NOW() - INTERVAL 10 DAY, 'e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'staff', 'staff', NOW() - INTERVAL 10 DAY, 'staff'),
    ('f1f1f1f1-0000-0000-0000-000000000003', 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'RECEIVED', NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 9 DAY, 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'admin', 'staff', NOW() - INTERVAL 9 DAY, 'admin'),
    ('f1f1f1f1-0000-0000-0000-000000000004', 'd2d2d2d2-d2d2-d2d2-d2d2-d2d2d2d2d2d2', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'RECEIVED', NOW() - INTERVAL 9 DAY, NOW() - INTERVAL 8 DAY, 'e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'staff', 'staff', NOW() - INTERVAL 8 DAY, 'staff'),
    ('f1f1f1f1-0000-0000-0000-000000000005', 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'RECEIVED', NOW() - INTERVAL 8 DAY, NOW() - INTERVAL 7 DAY, 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'admin', 'staff', NOW() - INTERVAL 7 DAY, 'admin'),
    ('f1f1f1f1-0000-0000-0000-000000000006', 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'RECEIVED', NOW() - INTERVAL 7 DAY, NOW() - INTERVAL 6 DAY, 'e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'staff', 'staff', NOW() - INTERVAL 6 DAY, 'staff'),
    ('f1f1f1f1-0000-0000-0000-000000000007', 'd2d2d2d2-d2d2-d2d2-d2d2-d2d2d2d2d2d2', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'RECEIVED', NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 5 DAY, 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'admin', 'staff', NOW() - INTERVAL 5 DAY, 'admin'),
    ('f1f1f1f1-0000-0000-0000-000000000008', 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'RECEIVED', NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 4 DAY, 'e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'staff', 'staff', NOW() - INTERVAL 4 DAY, 'staff'),
    ('f1f1f1f1-0000-0000-0000-000000000009', 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'PENDING', NOW() - INTERVAL 4 DAY, NULL, NULL, NULL, 'staff', NOW() - INTERVAL 4 DAY, 'staff'),
    ('f1f1f1f1-0000-0000-0000-000000000010', 'd2d2d2d2-d2d2-d2d2-d2d2-d2d2d2d2d2d2', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'PENDING', NOW() - INTERVAL 3 DAY, NULL, NULL, NULL, 'staff', NOW() - INTERVAL 3 DAY, 'staff'),
    ('f1f1f1f1-0000-0000-0000-000000000011', 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'PENDING', NOW() - INTERVAL 2 DAY, NULL, NULL, NULL, 'staff', NOW() - INTERVAL 2 DAY, 'staff'),
    ('f1f1f1f1-0000-0000-0000-000000000012', 'd2d2d2d2-d2d2-d2d2-d2d2-d2d2d2d2d2d2', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'PENDING', NOW() - INTERVAL 1 DAY, NULL, NULL, NULL, 'staff', NOW() - INTERVAL 1 DAY, 'staff');

INSERT INTO purchase_order_items (id, purchase_order_id, line_number, product_id, quantity, unit_cost, created_at, created_by, updated_at, updated_by) VALUES
    ('f2f2f2f2-0000-0000-0000-000000000001', 'f1f1f1f1-0000-0000-0000-000000000001', 1, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 50, 10.00, NOW() - INTERVAL 12 DAY, 'staff', NOW() - INTERVAL 12 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000002', 'f1f1f1f1-0000-0000-0000-000000000001', 2, 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 10, 80.00, NOW() - INTERVAL 12 DAY, 'staff', NOW() - INTERVAL 12 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000003', 'f1f1f1f1-0000-0000-0000-000000000002', 1, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 30, 9.50, NOW() - INTERVAL 11 DAY, 'staff', NOW() - INTERVAL 11 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000004', 'f1f1f1f1-0000-0000-0000-000000000003', 1, 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 5, 82.00, NOW() - INTERVAL 10 DAY, 'staff', NOW() - INTERVAL 10 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000005', 'f1f1f1f1-0000-0000-0000-000000000004', 1, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 20, 10.20, NOW() - INTERVAL 9 DAY, 'staff', NOW() - INTERVAL 9 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000006', 'f1f1f1f1-0000-0000-0000-000000000004', 2, 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 4, 79.00, NOW() - INTERVAL 9 DAY, 'staff', NOW() - INTERVAL 9 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000007', 'f1f1f1f1-0000-0000-0000-000000000005', 1, 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 6, 81.00, NOW() - INTERVAL 8 DAY, 'staff', NOW() - INTERVAL 8 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000008', 'f1f1f1f1-0000-0000-0000-000000000006', 1, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 40, 9.80, NOW() - INTERVAL 7 DAY, 'staff', NOW() - INTERVAL 7 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000009', 'f1f1f1f1-0000-0000-0000-000000000007', 1, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 25, 10.00, NOW() - INTERVAL 6 DAY, 'staff', NOW() - INTERVAL 6 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000010', 'f1f1f1f1-0000-0000-0000-000000000007', 2, 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 3, 80.50, NOW() - INTERVAL 6 DAY, 'staff', NOW() - INTERVAL 6 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000011', 'f1f1f1f1-0000-0000-0000-000000000008', 1, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 15, 9.90, NOW() - INTERVAL 5 DAY, 'staff', NOW() - INTERVAL 5 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000012', 'f1f1f1f1-0000-0000-0000-000000000009', 1, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 10, 10.00, NOW() - INTERVAL 4 DAY, 'staff', NOW() - INTERVAL 4 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000013', 'f1f1f1f1-0000-0000-0000-000000000009', 2, 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 2, 80.00, NOW() - INTERVAL 4 DAY, 'staff', NOW() - INTERVAL 4 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000014', 'f1f1f1f1-0000-0000-0000-000000000010', 1, 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 8, 78.00, NOW() - INTERVAL 3 DAY, 'staff', NOW() - INTERVAL 3 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000015', 'f1f1f1f1-0000-0000-0000-000000000011', 1, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 60, 9.70, NOW() - INTERVAL 2 DAY, 'staff', NOW() - INTERVAL 2 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000016', 'f1f1f1f1-0000-0000-0000-000000000012', 1, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 12, 10.10, NOW() - INTERVAL 1 DAY, 'staff', NOW() - INTERVAL 1 DAY, 'staff'),
    ('f2f2f2f2-0000-0000-0000-000000000017', 'f1f1f1f1-0000-0000-0000-000000000012', 2, 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 1, 82.00, NOW() - INTERVAL 1 DAY, 'staff', NOW() - INTERVAL 1 DAY, 'staff');
