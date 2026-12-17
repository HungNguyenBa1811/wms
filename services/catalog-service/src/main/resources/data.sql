-- Seed data for local development.
-- Runs on every startup after Hibernate creates the schema (ddl-auto: create wipes all tables first).
-- IDs are fixed so the Postman collection can reference them.
-- Audit columns (BaseEntity): created_at is required; created_by / updated_by hold a username, as JPA auditing would
-- write them (master data by admin, purchase orders by staff). Users have no created_by: they register without login.

INSERT INTO categories (id, name, description, created_at, created_by, updated_at, updated_by) VALUES
    ('11111111-1111-1111-1111-111111111111', 'Electronics', 'Electronic devices and accessories', NOW() - INTERVAL 30 DAY, 'admin', NOW() - INTERVAL 30 DAY, 'admin'),
    ('22222222-2222-2222-2222-222222222222', 'Furniture', 'Office and home furniture', NOW() - INTERVAL 30 DAY, 'admin', NOW() - INTERVAL 30 DAY, 'admin'),
    ('33333333-3333-3333-3333-333333333333', 'Grocery', 'Packaged food and beverages', NOW() - INTERVAL 30 DAY, 'admin', NOW() - INTERVAL 30 DAY, 'admin');

-- Products carry no expiry date: it belongs to the lot (inventory_lots), entered when a purchase order is received.
INSERT INTO products (id, product_code, name, description, price, category_id, created_at, created_by, updated_at, updated_by) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'SEED-001', 'Wireless Mouse', 'Seeded product', 15.50,
     '11111111-1111-1111-1111-111111111111', NOW(), 'admin', NOW(), 'admin'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'SEED-002', 'Office Chair', 'Seeded product', 120.00,
     '22222222-2222-2222-2222-222222222222', NOW(), 'admin', NOW(), 'admin');
