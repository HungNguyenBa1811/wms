-- Seed data for local development.
-- Runs on every startup after Hibernate creates the schema (ddl-auto: create wipes all tables first).
-- IDs are fixed so the Postman collection can reference them.
-- Audit columns (BaseEntity): created_at is required; created_by / updated_by hold a username, as JPA auditing would
-- write them (master data by admin, purchase orders by staff). Users have no created_by: they register without login.

-- Product ids refer to the fixed seed in catalog-service. No cross-schema foreign keys.
-- Users live in identity-service (schema wms_identity, its own data.sql). This schema only keeps a user's id
-- (stock_movements.performed_by), copied from the JWT:
-- e1e1... = admin, e2e2... = staff, same ids as the identity seed.

INSERT INTO warehouses (id, warehouse_code, name, location, created_at, created_by, updated_at, updated_by) VALUES
    ('c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'WH-001', 'Main Warehouse', 'Ho Chi Minh City', NOW(), 'admin', NOW(), 'admin'),
    ('c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'WH-002', 'North Warehouse', 'Ha Noi', NOW(), 'admin', NOW(), 'admin');

INSERT INTO inventory (id, warehouse_id, product_id, quantity, updated_at, created_at, created_by, updated_by) VALUES
    ('f4f4f4f4-0000-0000-0000-000000000001', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 120, NOW(), NOW() - INTERVAL 11 DAY, 'admin', 'staff'),
    ('f4f4f4f4-0000-0000-0000-000000000002', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 19, NOW(), NOW() - INTERVAL 11 DAY, 'admin', 'staff'),
    ('f4f4f4f4-0000-0000-0000-000000000003', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 60, NOW(), NOW() - INTERVAL 11 DAY, 'admin', 'staff'),
    ('f4f4f4f4-0000-0000-0000-000000000004', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 9, NOW(), NOW() - INTERVAL 11 DAY, 'admin', 'staff');

-- One lot per received PO item (lot number SEED-PO<po>-<A|B>), expiry_date NULL: the seeded products do not expire.
-- For each (warehouse, product) the lot quantities add up to the inventory row above.
INSERT INTO inventory_lots (id, warehouse_id, product_id, lot_number, expiry_date, quantity, created_at, created_by, updated_at, updated_by) VALUES
    ('f5f5f5f5-0000-0000-0000-000000000001', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'SEED-PO01-A', NULL, 50, NOW() - INTERVAL 11 DAY, 'admin', NOW() - INTERVAL 11 DAY, 'admin'),
    ('f5f5f5f5-0000-0000-0000-000000000002', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'SEED-PO01-B', NULL, 10, NOW() - INTERVAL 11 DAY, 'admin', NOW() - INTERVAL 11 DAY, 'admin'),
    ('f5f5f5f5-0000-0000-0000-000000000003', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'SEED-PO02-A', NULL, 30, NOW() - INTERVAL 10 DAY, 'staff', NOW() - INTERVAL 10 DAY, 'staff'),
    ('f5f5f5f5-0000-0000-0000-000000000004', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'SEED-PO03-B', NULL, 5, NOW() - INTERVAL 9 DAY, 'admin', NOW() - INTERVAL 9 DAY, 'admin'),
    ('f5f5f5f5-0000-0000-0000-000000000005', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'SEED-PO04-A', NULL, 20, NOW() - INTERVAL 8 DAY, 'staff', NOW() - INTERVAL 8 DAY, 'staff'),
    ('f5f5f5f5-0000-0000-0000-000000000006', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'SEED-PO04-B', NULL, 4, NOW() - INTERVAL 8 DAY, 'staff', NOW() - INTERVAL 8 DAY, 'staff'),
    ('f5f5f5f5-0000-0000-0000-000000000007', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'SEED-PO05-B', NULL, 6, NOW() - INTERVAL 7 DAY, 'admin', NOW() - INTERVAL 7 DAY, 'admin'),
    ('f5f5f5f5-0000-0000-0000-000000000008', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'SEED-PO06-A', NULL, 40, NOW() - INTERVAL 6 DAY, 'staff', NOW() - INTERVAL 6 DAY, 'staff'),
    ('f5f5f5f5-0000-0000-0000-000000000009', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'SEED-PO07-A', NULL, 25, NOW() - INTERVAL 5 DAY, 'admin', NOW() - INTERVAL 5 DAY, 'admin'),
    ('f5f5f5f5-0000-0000-0000-000000000010', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'SEED-PO07-B', NULL, 3, NOW() - INTERVAL 5 DAY, 'admin', NOW() - INTERVAL 5 DAY, 'admin'),
    ('f5f5f5f5-0000-0000-0000-000000000011', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'SEED-PO08-A', NULL, 15, NOW() - INTERVAL 4 DAY, 'staff', NOW() - INTERVAL 4 DAY, 'staff');

INSERT INTO stock_movements (id, product_id, warehouse_id, lot_id, performed_by, movement_type, quantity, reason, created_at, created_by, updated_at, updated_by) VALUES
    ('f3f3f3f3-0000-0000-0000-000000000001', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'f5f5f5f5-0000-0000-0000-000000000001', 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'IN', 50, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000001', NOW() - INTERVAL 11 DAY, 'admin', NOW() - INTERVAL 11 DAY, 'admin'),
    ('f3f3f3f3-0000-0000-0000-000000000002', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'f5f5f5f5-0000-0000-0000-000000000002', 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'IN', 10, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000001', NOW() - INTERVAL 11 DAY, 'admin', NOW() - INTERVAL 11 DAY, 'admin'),
    ('f3f3f3f3-0000-0000-0000-000000000003', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'f5f5f5f5-0000-0000-0000-000000000003', 'e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'IN', 30, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000002', NOW() - INTERVAL 10 DAY, 'staff', NOW() - INTERVAL 10 DAY, 'staff'),
    ('f3f3f3f3-0000-0000-0000-000000000004', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'f5f5f5f5-0000-0000-0000-000000000004', 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'IN', 5, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000003', NOW() - INTERVAL 9 DAY, 'admin', NOW() - INTERVAL 9 DAY, 'admin'),
    ('f3f3f3f3-0000-0000-0000-000000000005', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'f5f5f5f5-0000-0000-0000-000000000005', 'e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'IN', 20, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000004', NOW() - INTERVAL 8 DAY, 'staff', NOW() - INTERVAL 8 DAY, 'staff'),
    ('f3f3f3f3-0000-0000-0000-000000000006', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'f5f5f5f5-0000-0000-0000-000000000006', 'e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'IN', 4, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000004', NOW() - INTERVAL 8 DAY, 'staff', NOW() - INTERVAL 8 DAY, 'staff'),
    ('f3f3f3f3-0000-0000-0000-000000000007', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'f5f5f5f5-0000-0000-0000-000000000007', 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'IN', 6, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000005', NOW() - INTERVAL 7 DAY, 'admin', NOW() - INTERVAL 7 DAY, 'admin'),
    ('f3f3f3f3-0000-0000-0000-000000000008', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2', 'f5f5f5f5-0000-0000-0000-000000000008', 'e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'IN', 40, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000006', NOW() - INTERVAL 6 DAY, 'staff', NOW() - INTERVAL 6 DAY, 'staff'),
    ('f3f3f3f3-0000-0000-0000-000000000009', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'f5f5f5f5-0000-0000-0000-000000000009', 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'IN', 25, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000007', NOW() - INTERVAL 5 DAY, 'admin', NOW() - INTERVAL 5 DAY, 'admin'),
    ('f3f3f3f3-0000-0000-0000-000000000010', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'f5f5f5f5-0000-0000-0000-000000000010', 'e1e1e1e1-e1e1-e1e1-e1e1-e1e1e1e1e1e1', 'IN', 3, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000007', NOW() - INTERVAL 5 DAY, 'admin', NOW() - INTERVAL 5 DAY, 'admin'),
    ('f3f3f3f3-0000-0000-0000-000000000011', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1', 'f5f5f5f5-0000-0000-0000-000000000011', 'e2e2e2e2-e2e2-e2e2-e2e2-e2e2e2e2e2e2', 'IN', 15, 'Receive purchase order f1f1f1f1-0000-0000-0000-000000000008', NOW() - INTERVAL 4 DAY, 'staff', NOW() - INTERVAL 4 DAY, 'staff');
