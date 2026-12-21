"""Measure FEFO on a connection-local copy of inventory_lots. Run from the repo root."""
import os
from getpass import getpass
from time import perf_counter_ns

import pymysql

from benchmark import RUNS, WARMUP, measure, report


COLUMNS = "id, warehouse_id, product_id, lot_number, expiry_date, quantity, created_at, updated_at"
ORDER = "CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END, expiry_date"
PAGE = f"SELECT {COLUMNS}, created_by, updated_by FROM trial_lots ORDER BY {ORDER}"
INDEX = """ALTER TABLE trial_lots
    ADD COLUMN no_expiry INT GENERATED ALWAYS AS
        (CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END) STORED,
    ADD INDEX trial_fefo(no_expiry, expiry_date)"""


def write_batch(c, label, query):
    samples = []
    for _ in range(WARMUP + RUNS):
        c.execute("START TRANSACTION")
        try:
            start = perf_counter_ns()
            affected = c.execute(query)
            samples.append((perf_counter_ns() - start) / 1e6)
            # MySQL counts two affected rows for each existing row changed by a duplicate-key update.
            expected = 1000 if label == "upsert-existing" else 500
            if affected != expected:
                raise RuntimeError(f"{label}: expected {expected} affected rows, got {affected}")
        finally:
            c.execute("ROLLBACK")
    report(label, samples)


def check_pages(c, reference):
    # Check the first pages, the NULL boundary and the final page using bound LIMIT parameters.
    c.execute("PREPARE fefo FROM %s", (PAGE + ", id LIMIT ?, ?",))
    try:
        for offset in (0, 20, 40, 20000, 26640, 26660, 26680, 39980):
            c.execute("SET @off=%s, @size=20", (offset,))
            c.execute("EXECUTE fefo USING @off, @size")
            rows = [(row[0], row[4]) for row in c.fetchall()]
            if rows != reference[offset:offset + 20]:
                raise RuntimeError(f"Unexpected lot order at offset {offset}")
    finally:
        c.execute("DEALLOCATE PREPARE fefo")
    print("expiry_date + id: 8 pages match the reference, including the NULL boundary")
    ids = []
    for offset in (0, 20, 40):
        c.execute(PAGE + " LIMIT %s,20", (offset,))
        ids.extend(row[0] for row in c.fetchall())
    print("without id: distinct IDs in first 60 results:", len(set(ids)))


def experiment(c):
    c.execute("SELECT VERSION(), @@innodb_buffer_pool_size, @@transaction_isolation")
    print("MySQL / buffer pool bytes / isolation:", c.fetchone())
    c.execute("CREATE TEMPORARY TABLE trial_lots LIKE inventory_lots")
    c.execute("CREATE TEMPORARY TABLE seq (n INT PRIMARY KEY)")
    c.execute("""INSERT INTO seq WITH RECURSIVE numbers(n) AS
                 (SELECT 0 UNION ALL SELECT n+1 FROM numbers WHERE n<199)
                 SELECT a.n*200+b.n FROM numbers a CROSS JOIN numbers b""")
    c.execute(f"""INSERT INTO trial_lots ({COLUMNS})
              SELECT MD5(n), LPAD(n%20,36,'0'), LPAD(n DIV 20 % 50,36,'0'), n,
                     IF(n%3=0,NULL,DATE_ADD('2027-01-01', INTERVAL (n%365) DAY)),
                     1, NOW(), NOW() FROM seq""")
    c.execute("SELECT id, expiry_date FROM trial_lots")
    reference = sorted(c.fetchall(), key=lambda r: (r[1] is None, r[1], r[0]))
    print("rows:", len(reference), "NULL:", sum(row[1] is None for row in reference))
    # Prebuild VALUES so client-side formatting is outside the measured interval.
    batches = {}
    for label, start in (("upsert-new", 40000), ("upsert-existing", 0)):
        values = ",".join(
            f"(MD5('new-{n}'),'{n%20:036}','{n//20%50:036}','{n}',"
            f"IF({n}%3=0,NULL,DATE_ADD('2027-01-01', INTERVAL {n%365} DAY)),1,NOW(),NOW())"
            for n in range(start, start + 500))
        batches[label] = (f"INSERT INTO trial_lots ({COLUMNS}) VALUES {values} AS incoming "
                          "ON DUPLICATE KEY UPDATE quantity=trial_lots.quantity+incoming.quantity,"
                          " updated_at=incoming.updated_at")
    batches["change-expiry"] = """UPDATE trial_lots SET expiry_date=COALESCE(
        DATE_ADD(expiry_date, INTERVAL 1 DAY),'2028-01-01') ORDER BY id LIMIT 500"""
    for stage in ("before", "after"):
        print(stage)
        if stage == "after":
            c.execute(INDEX)
        check_pages(c, reference)
        measure(c, "default", PAGE + " LIMIT 20")
        measure(c, "stable", PAGE + ", id LIMIT 20")
        measure(c, "deep", PAGE + ", id LIMIT 20000,20")
        measure(c, "count", "SELECT COUNT(id) FROM trial_lots")
        for label, sql in batches.items():
            write_batch(c, label, sql)


if __name__ == "__main__":
    with pymysql.connect(host="localhost", user=os.getenv("MYSQL_USER", "root"),
                         database=os.getenv("MYSQL_DATABASE", "wms_inventory"),
                         password=getpass("MySQL password: "), autocommit=True) as connection:
        experiment(connection.cursor())
