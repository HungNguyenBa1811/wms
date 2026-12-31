-- Seed data for local development.
-- Runs on every startup after Hibernate creates the schema (ddl-auto: create wipes all tables first).
-- IDs are fixed so the Postman collection can reference them.
-- Audit columns (BaseEntity): created_at is required; created_by / updated_by hold a username, as JPA auditing would
-- write them (master data by admin, purchase orders by staff). Users have no created_by: they register without login.

INSERT INTO categories (id, name, description, created_at, created_by, updated_at, updated_by) VALUES
    ('11111111-1111-1111-1111-111111111111', 'Electronics', 'Electronic devices and accessories', NOW() - INTERVAL 30 DAY, 'admin', NOW() - INTERVAL 30 DAY, 'admin'),
    ('22222222-2222-2222-2222-222222222222', 'Furniture', 'Office and home furniture', NOW() - INTERVAL 30 DAY, 'admin', NOW() - INTERVAL 30 DAY, 'admin'),
    ('33333333-3333-3333-3333-333333333333', 'Grocery', 'Packaged food and beverages', NOW() - INTERVAL 30 DAY, 'admin', NOW() - INTERVAL 30 DAY, 'admin'),
    ('44444444-4444-4444-4444-444444444444', 'Personal Care', 'Soap, skin care and hygiene', NOW() - INTERVAL 70 DAY, 'admin', NOW() - INTERVAL 70 DAY, 'admin'),
    ('55555555-5555-5555-5555-555555555555', 'Stationery', 'Paper, pens and office supplies', NOW() - INTERVAL 70 DAY, 'admin', NOW() - INTERVAL 70 DAY, 'admin'),
    ('66666666-6666-6666-6666-666666666666', 'Health', 'Supplements and medical supplies', NOW() - INTERVAL 70 DAY, 'admin', NOW() - INTERVAL 70 DAY, 'admin');

-- Products carry no expiry date: it belongs to the lot (inventory_lots), entered when a purchase order is received.
INSERT INTO products (id, product_code, name, description, price, category_id, created_at, created_by, updated_at, updated_by) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'SEED-001', 'Wireless Mouse', 'Seeded product', 15.50,
     '11111111-1111-1111-1111-111111111111', NOW(), 'admin', NOW(), 'admin'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'SEED-002', 'Office Chair', 'Seeded product', 120.00,
     '22222222-2222-2222-2222-222222222222', NOW(), 'admin', NOW(), 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000003', 'SEED-003', 'Mechanical Keyboard', 'Hot-swappable switches, 87 keys', 64.00,
     '11111111-1111-1111-1111-111111111111', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000004', 'SEED-004', '27-inch Monitor', 'QHD, 75 Hz, HDMI and DisplayPort', 219.00,
     '11111111-1111-1111-1111-111111111111', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000005', 'SEED-005', 'USB-C Cable 1 m', '60 W charging and data', 7.50,
     '11111111-1111-1111-1111-111111111111', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000006', 'SEED-006', 'Standing Desk', 'Electric, 140 x 70 cm', 340.00,
     '22222222-2222-2222-2222-222222222222', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000007', 'SEED-007', 'Filing Cabinet', 'Three drawers, lockable', 145.00,
     '22222222-2222-2222-2222-222222222222', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000008', 'SEED-008', 'Instant Coffee 200 g', 'Jar, 12 per case', 6.90,
     '33333333-3333-3333-3333-333333333333', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000009', 'SEED-009', 'Green Tea 100 bags', 'Box of 100 tea bags', 5.40,
     '33333333-3333-3333-3333-333333333333', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000010', 'SEED-010', 'Olive Oil 1 L', 'Extra virgin, glass bottle', 12.80,
     '33333333-3333-3333-3333-333333333333', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000011', 'SEED-011', 'Jasmine Rice 5 kg', 'Bag of 5 kg', 9.60,
     '33333333-3333-3333-3333-333333333333', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000012', 'SEED-012', 'Hand Soap 500 ml', 'Pump bottle', 3.80,
     '44444444-4444-4444-4444-444444444444', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000013', 'SEED-013', 'Sunscreen SPF 50', 'Tube of 50 ml', 14.20,
     '44444444-4444-4444-4444-444444444444', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000014', 'SEED-014', 'A4 Paper 500 sheets', '80 gsm', 5.10,
     '55555555-5555-5555-5555-555555555555', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000015', 'SEED-015', 'Ballpoint Pens (12)', 'Blue ink, box of 12', 4.30,
     '55555555-5555-5555-5555-555555555555', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000016', 'SEED-016', 'Vitamin C 500 mg', 'Bottle of 60 tablets', 8.70,
     '66666666-6666-6666-6666-666666666666', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin'),
    ('aaaaaaaa-0000-0000-0000-000000000017', 'SEED-017', 'Medical Masks (50)', 'Three layers, box of 50', 6.50,
     '66666666-6666-6666-6666-666666666666', NOW() - INTERVAL 65 DAY, 'admin', NOW() - INTERVAL 65 DAY, 'admin');
