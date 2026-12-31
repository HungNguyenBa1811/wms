-- For a database that already holds data, run once before the first start with RabbitMQ.
-- Stop Purchasing and Inventory and back up first. New databases get these tables from Hibernate.
-- retry_count and next_retry_at stay, so that the previous version can still be started on this database.

ALTER TABLE wms_purchasing.purchase_orders ADD COLUMN receipt_due_at DATETIME(6) NULL;

CREATE TABLE wms_purchasing.outbox_messages (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    type VARCHAR(100) NOT NULL,
    payload LONGTEXT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    attempts INT NOT NULL,
    next_attempt_at DATETIME(6) NOT NULL,
    sent_at DATETIME(6) NULL,
    last_error TEXT NULL,
    INDEX idx_outbox_due (sent_at, next_attempt_at)
);

CREATE TABLE wms_purchasing.processed_messages (
    message_id VARCHAR(36) NOT NULL,
    queue VARCHAR(100) NOT NULL,
    processed_at DATETIME(6) NOT NULL,
    PRIMARY KEY (message_id, queue),
    INDEX idx_processed_at (processed_at)
);

CREATE TABLE wms_inventory.outbox_messages LIKE wms_purchasing.outbox_messages;
CREATE TABLE wms_inventory.processed_messages LIKE wms_purchasing.processed_messages;

-- The job class is gone, Quartz would fail to load it at every start
DELETE FROM wms_purchasing.QRTZ_FIRED_TRIGGERS WHERE JOB_NAME = 'receipt-retry';
DELETE FROM wms_purchasing.QRTZ_CRON_TRIGGERS WHERE TRIGGER_NAME = 'receipt-retry';
DELETE FROM wms_purchasing.QRTZ_TRIGGERS WHERE TRIGGER_NAME = 'receipt-retry';
DELETE FROM wms_purchasing.QRTZ_JOB_DETAILS WHERE JOB_NAME = 'receipt-retry';

-- Orders that were RECEIVING have no due time, so they count as overdue: send them again or reconcile them
