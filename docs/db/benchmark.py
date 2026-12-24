"""Run on MySQL 8 with PyMySQL. Only session-local temporary tables are populated."""
import os
from getpass import getpass
from statistics import median
from time import perf_counter_ns

import pymysql


WARMUP = 3
RUNS = 21


def report(label, samples):
    times = sorted(samples[WARMUP:])
    # Nearest-rank percentile.
    p95 = times[(95 * len(times) - 1) // 100]
    print(f"{label}: median {median(times):.3f} ms, p95 {p95:.3f} ms")
    print("samples (ms):", " ".join(f"{ms:.3f}" for ms in samples[WARMUP:]))


def measure(cursor, label, query):
    print(query)
    cursor.execute("EXPLAIN ANALYZE " + query)
    print(cursor.fetchone()[0])
    samples = []
    for _ in range(WARMUP + RUNS):
        start = perf_counter_ns()
        cursor.execute(query)
        rows = cursor.fetchall()
        samples.append((perf_counter_ns() - start) / 1e6)
    report(label, samples)
    print("result:", rows[0][0] if "COUNT(" in query else f"{len(rows)} rows")


def measure_write(cursor, label, query):
    # Undo each batch outside the timer. No change to the next sample's logical data.
    print(query)
    samples = []
    for _ in range(WARMUP + RUNS):
        cursor.execute("START TRANSACTION")
        try:
            start = perf_counter_ns()
            affected = cursor.execute(query)
            samples.append((perf_counter_ns() - start) / 1e6)
            if affected != 500:
                raise RuntimeError(f"Expected 500 rows, got {affected}")
        finally:
            cursor.execute("ROLLBACK")
    report(label, samples)


def benchmark(c, purchasing, inventory):
    for schema in (purchasing, inventory):
        if not schema.replace("_", "").isalnum():
            raise ValueError("Invalid schema name")
    c.execute("SELECT VERSION(), @@innodb_buffer_pool_size, @@transaction_isolation")
    print("MySQL / buffer pool bytes / isolation:", c.fetchone())
    c.execute(f"USE `{purchasing}`")
    c.execute("CREATE TEMPORARY TABLE bench_po LIKE purchase_orders")
    index = "idx_purchase_order_warehouse_status"
    c.execute(f"SHOW INDEX FROM bench_po WHERE Key_name = '{index}'")
    if c.fetchall():
        c.execute(f"ALTER TABLE bench_po DROP INDEX {index}")
    c.execute("CREATE TEMPORARY TABLE seq (n INT PRIMARY KEY)")
    c.execute("""INSERT INTO seq WITH RECURSIVE numbers(n) AS
                 (SELECT 0 UNION ALL SELECT n+1 FROM numbers WHERE n<199)
                 SELECT a.n*200+b.n FROM numbers a CROSS JOIN numbers b""")
    c.execute("""INSERT INTO bench_po (id,supplier_id,warehouse_id,status,created_at)
                 SELECT UUID(), UUID(), LPAD(n%100,36,'0'),
                        IF(n%7=0 AND n%100<>99,'PENDING','RECEIVED'),
                        TIMESTAMPADD(SECOND,n,'2026-01-01') FROM seq""")
    c.execute("CREATE TEMPORARY TABLE bench_item LIKE purchase_order_items")
    c.execute("""INSERT INTO bench_item
                 (id,purchase_order_id,product_id,quantity,unit_cost,created_at)
                 SELECT UUID(),p.id,LPAD(i.n,36,'0'),2,100,p.created_at
                 FROM bench_po p CROSS JOIN (SELECT 1 n UNION ALL SELECT 2) i""")
    for stage in ("before", "after"):
        print(stage)
        if stage == "after":
            c.execute(f"CREATE INDEX {index} ON bench_po(warehouse_id,status)")
        for warehouse in (99, 12):
            measure(c, f"open-{warehouse}", f"""SELECT id FROM bench_po WHERE warehouse_id='{warehouse:036}'
                           AND status <> 'RECEIVED' LIMIT 1""")
        measure(c, "ids", """SELECT id FROM bench_po WHERE status='PENDING'
                      ORDER BY created_at DESC LIMIT 20""")

        measure(c, "page-with-items", """SELECT p.*, i.* FROM
                (SELECT * FROM bench_po WHERE status='PENDING'
                 ORDER BY created_at DESC LIMIT 20) p
                LEFT JOIN bench_item i ON p.id=i.purchase_order_id ORDER BY p.created_at DESC""")
        measure(c, "pending-count", "SELECT COUNT(*) FROM bench_po WHERE status='PENDING'")
        measure(c, "warehouse-page", f"""SELECT * FROM bench_po
                WHERE warehouse_id='{12:036}' ORDER BY created_at DESC LIMIT 20""")
        measure_write(c, "insert-500", """INSERT INTO bench_po
                (id,supplier_id,warehouse_id,status,created_at)
                SELECT UUID(),UUID(),LPAD(n%100,36,'0'),'PENDING',NOW()
                FROM seq WHERE n<500""")
        measure_write(c, "transition-500", """UPDATE bench_po SET status='RECEIVING'
                WHERE status='PENDING' ORDER BY created_at DESC LIMIT 500""")

    c.execute(f"CREATE TEMPORARY TABLE bench_lot LIKE `{inventory}`.inventory")
    c.execute(f"CREATE TEMPORARY TABLE bench_move LIKE `{inventory}`.stock_movements")
    c.execute("""INSERT INTO bench_lot (id,warehouse_id,product_id,lot_number,expiry_date,quantity,created_at)
                 SELECT UUID(), LPAD(n%20,36,'0'), LPAD(n DIV 20 % 50,36,'0'), n,
                        IF(n%3=0,NULL,DATE_ADD('2027-01-01', INTERVAL (n%365) DAY)),
                        1, TIMESTAMPADD(SECOND,n,'2026-01-01') FROM seq""")
    c.execute("""INSERT INTO bench_move
                 (id,warehouse_id,product_id,inventory_id,performed_by,movement_type,quantity,reason,created_at)
                 SELECT UUID(),warehouse_id,product_id,id,'staff','IN',1,'benchmark',created_at FROM bench_lot""")
    filters = f"warehouse_id='{12:036}' AND product_id='{7:036}'"
    measure(c, "lot-after-upsert", f"""SELECT * FROM bench_lot WHERE {filters}
            AND lot_number IN ('152','1152')""")
    totals = """SELECT warehouse_id, product_id, SUM(quantity) AS quantity,
                       MIN(created_at) AS created_at, MAX(updated_at) AS updated_at
                FROM bench_lot GROUP BY warehouse_id, product_id"""
    measure(c, "total-single", f"SELECT * FROM ({totals}) t WHERE {filters}")
    measure(c, "total-page", f"""SELECT * FROM ({totals}) t
            ORDER BY updated_at DESC, warehouse_id, product_id LIMIT 20""")
    measure(c, "total-count", f"SELECT COUNT(*) FROM ({totals}) t")
    fefo = """SELECT id, warehouse_id, product_id, lot_number, expiry_date, quantity,
                     created_at, created_by, updated_at, updated_by FROM bench_lot
              ORDER BY CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END, expiry_date, id LIMIT 20"""
    measure(c, "fefo-all", fefo)
    measure(c, "fefo", f"""SELECT * FROM bench_lot WHERE {filters}
                   ORDER BY CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END, expiry_date, id LIMIT 20""")
    measure(c, "movement-page", f"""SELECT m.*, l.* FROM bench_move m JOIN bench_lot l ON l.id=m.inventory_id
                   WHERE m.warehouse_id='{12:036}' AND m.product_id='{7:036}'
                   ORDER BY m.created_at DESC LIMIT 20""")
    measure(c, "movement-all", """SELECT m.*, l.* FROM bench_move m JOIN bench_lot l ON l.id=m.inventory_id
            ORDER BY m.created_at DESC LIMIT 20""")
    measure(c, "movement-count-all", "SELECT COUNT(*) FROM bench_move")
    measure(c, "movement-count", f"SELECT COUNT(*) FROM bench_move WHERE {filters}")

    # Trial only, on the session-local copy. Check if MySQL recognizes the ORM expression.
    c.execute("""ALTER TABLE bench_lot ADD COLUMN no_expiry INT
                 GENERATED ALWAYS AS (CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END) STORED,
                 ADD INDEX trial_fefo (no_expiry, expiry_date)""")
    measure(c, "fefo-trial-expression", fefo)
    measure(c, "fefo-trial-column", fefo.replace(
        "CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END", "no_expiry"))


if __name__ == "__main__":
    with pymysql.connect(host="localhost", user=os.getenv("MYSQL_USER", "root"),
                         password=getpass("MySQL password: "), autocommit=True) as connection:
        benchmark(connection.cursor(), "wms_purchasing", "wms_inventory")
