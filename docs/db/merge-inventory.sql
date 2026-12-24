-- MySQL 8. Run in the Inventory database with writers stopped and a verified backup.
-- Keep the old totals for reconciliation. DDL commits implicitly; retry after interruption.
DROP PROCEDURE IF EXISTS wms_merge_inventory_lots;
DELIMITER //
CREATE PROCEDURE wms_merge_inventory_lots()
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables
               WHERE table_schema = DATABASE() AND table_name = 'inventory_lots') THEN
        IF EXISTS (SELECT 1 FROM inventory i LEFT JOIN (
                      SELECT warehouse_id, product_id, SUM(quantity) AS total
                      FROM inventory_lots GROUP BY warehouse_id, product_id
                   ) l USING (warehouse_id, product_id)
                   WHERE l.total IS NULL OR i.quantity <> l.total)
           OR EXISTS (SELECT 1 FROM inventory_lots l LEFT JOIN inventory i USING (warehouse_id, product_id)
                      WHERE i.id IS NULL) THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Reconcile inventory totals with lots before migration';
        END IF;
        IF EXISTS (SELECT 1 FROM stock_movements m LEFT JOIN inventory_lots l ON l.id = m.lot_id
                   WHERE l.id IS NULL OR m.product_id <> l.product_id OR m.warehouse_id <> l.warehouse_id) THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Movement does not match its lot';
        END IF;
        RENAME TABLE inventory TO inventory_totals_backup, inventory_lots TO inventory;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'inventory' AND column_name = 'lot_number') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Expected lot-based inventory';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'stock_movements' AND column_name = 'lot_id') THEN
        ALTER TABLE stock_movements RENAME COLUMN lot_id TO inventory_id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics
                   WHERE table_schema = DATABASE() AND table_name = 'inventory' AND index_name = 'idx_inventory_product') THEN
        ALTER TABLE inventory ADD INDEX idx_inventory_product (product_id);
    END IF;
END//
DELIMITER ;
CALL wms_merge_inventory_lots();
DROP PROCEDURE wms_merge_inventory_lots;
