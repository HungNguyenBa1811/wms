# Mốc 5 · Hiệu năng database

## 22/12/2026 · Chi phí tính tổng khi đọc

Trên MySQL local, 40.000 lô được chia đều cho 20 kho và 50 sản phẩm mỗi kho, tương ứng 1.000 nhóm, mỗi nhóm 40 lô. Bảng đối chứng có 1.000 dòng tổng và khóa duy nhất theo kho, sản phẩm. Mỗi ô là trung vị 9 lần đọc qua PyMySQL sau 3 lần làm nóng. Truy vấn lấy tối đa 20 dòng theo `updated_at DESC, id`, bao gồm thời gian nhận kết quả. Đo riêng câu SELECT dữ liệu, chưa gồm COUNT, ánh xạ Java hay HTTP.

| Phạm vi | Tổng lưu sẵn | SUM từ lô |
|---|---:|---:|
| Một sản phẩm trong một kho | 1,556 ms | 2,917 ms |
| Trang đầu một kho | 2,509 ms | 25,781 ms |
| Trang đầu toàn hệ thống | 2,497 ms | 288,043 ms |

Truy vấn mới gom nhóm trước khi sắp xếp và phân trang. `InventoryEntity` lấy người tạo từ lô đầu tiên ở truy vấn ngoài. Thiết kế giảm một lần ghi tổng khi nhận hàng, đổi lại chi phí đọc tăng rõ nhất khi xem tất cả các kho. Số đo trên dữ liệu giả lập phụ thuộc cấu hình máy, phân bố lô và tải tại thời điểm chạy.

[Benchmark bảng tạm](../db/benchmark.py) có các phép đo riêng cho SUM một mã, trang tổng và COUNT. Các phép đo này tách phần gom nhóm khỏi truy vấn tìm người tạo. Các file kết quả ngày 18/12 bên dưới thuộc schema cũ.

### Quyết định cuối ngày 22/12 · Hoãn tối ưu SUM

Lượt đo bổ sung trên MySQL 8.0.45 dùng cùng quy mô 40.000 lô và trang đầu 20 nhóm toàn hệ thống. Mỗi câu SQL chạy 4 lần, bỏ lượt đầu và lấy trung vị 3 lượt sau. Cột cuối cộng hai trung vị để ước lượng chi phí SQL, chưa bao gồm Java và HTTP.

| Phương án | Lấy trang | Đếm nhóm | Tổng ước tính |
|---|---:|---:|---:|
| Hiện tại | 285,37 ms | 293,16 ms | 578,53 ms |
| Thử nghiệm trên schema riêng | 148,43 ms | 30,73 ms | 179,16 ms |

`EXPLAIN ANALYZE` cho thấy truy vấn đếm hiện tại tính lại SUM, MIN và MAX. Bản thử nghiệm dùng `COUNT(DISTINCT warehouse_id, product_id)` và mở rộng index thành `(warehouse_id, product_id, expiry_date, quantity, created_at, updated_at)` để MySQL đọc đủ dữ liệu tổng hợp từ index.

Giữ truy vấn và index hiện tại vì thời gian SQL đo được dưới mục tiêu 1 giây. Khi xem xét lại, đo thêm p95 dưới tải đồng thời, chi phí upsert và kiểm tra các bộ lọc, sắp xếp, trang sâu trước khi triển khai.

## 18/12/2026 · Trước khi gộp bảng

**Giữ index `purchase_orders(warehouse_id, status)` đã thêm ở Mốc 5.** Khi kiểm tra một kho đã nhận hết đơn, MySQL đọc 400 thay vì 40.000 dòng. Trung vị giảm từ 63,212 xuống 1,644 ms. Đổi lại, thời gian cập nhật trạng thái 500 PO trong một câu lệnh tăng từ 27,076 lên 49,291 ms. Cần cân nhắc tỷ lệ đọc và ghi thực tế trước khi triển khai trên dữ liệu lớn.

**[Thử nghiệm FEFO tiếp theo](fefo.md) xác nhận cần thêm ID để phân trang ổn định khi nhiều lô trùng hạn.** Ở lượt đo đầu, trang 20 lô mất 71,561 ms và quét 40.000 dòng. Thử nghiệm thêm cột tính toán và index trên bản sao giảm còn 1,945 ms với cùng biểu thức sắp xếp. Chưa thay đổi schema Inventory trong ứng dụng.

[Script benchmark](../db/benchmark.py) · [SQL, EXPLAIN ANALYZE và toàn bộ mẫu đo](../db/benchmark-results.txt) · [Lượt đo đối chiếu](../db/benchmark-control.txt)

## 1. Cách đo

- MySQL 8.0.45 local, InnoDB buffer pool 128 MiB, isolation `REPEATABLE READ`. Một kết nối PyMySQL, đã dừng năm tiến trình ứng dụng thử nghiệm trước khi đo. Không có tải đồng thời do benchmark tạo ra.
- Dùng `CREATE TEMPORARY TABLE ... LIKE` để lấy cấu trúc cột và index từ hai schema của ứng dụng. Bảng tạm không sao chép foreign key. Dữ liệu được sinh riêng và mất khi đóng kết nối.
- Purchasing có 40.000 đơn, 100 kho, 400 đơn mỗi kho. Kho 99 đã nhận hết. Các kho khác có đơn PENDING khi số thứ tự chia hết cho 7. Tổng cộng 5.658 PENDING, 34.342 RECEIVED và 80.000 item, mỗi đơn 2 dòng. Thời gian tạo tăng một giây mỗi đơn.
- Inventory có 40.000 lô và 40.000 biến động. 20 kho × 50 sản phẩm × 40 lô. Mỗi lô có một biến động, khoảng một phần ba số lô không có hạn. Tổng cộng 200.000 dòng nghiệp vụ trên bốn bảng.
- Mỗi câu chạy 3 lượt làm nóng rồi lấy 21 mẫu. Median là mẫu thứ 11 và p95 là mẫu thứ 20 khi xếp tăng dần. Thời gian tính bằng ms, từ lúc gọi execute đến khi đọc hết kết quả, gồm chi phí localhost và PyMySQL. Tách riêng lượt `EXPLAIN ANALYZE` cho SELECT. Không cộng thời gian của các nút con vào nút cha.
- Mỗi lô ghi chạy trong giao dịch riêng, kiểm tra đủ 500 dòng, rollback sau khi dừng đồng hồ. Các số đo ghi không gồm COMMIT, đồng bộ log hay thời gian chờ khóa từ giao dịch khác. UUID do MySQL sinh có đặc điểm phân bố khác UUID ngẫu nhiên của ứng dụng.
- Đo trước rồi sau trên cùng dữ liệu, bỏ index cần thử trên bản sao trước khi bắt đầu. Hai lượt chạy độc lập giúp kiểm tra độ ổn định. Lượt đối chiếu dùng `SELECT *` cho FEFO trước khi thêm cột thử nghiệm, cùng tập cột, chưa thử index FEFO. Bảng dưới dùng lượt đầy đủ có 25 phép đo. Đợt đầu Mốc 5 dùng 9 mẫu và 120.000 dòng, ghi nhận 75,916 → 1,858 ms cho kho 99. Không gộp các đợt để tính trung vị.

## 2. Kiểm tra SQL thực tế qua Gateway

Bật log SQL của Hibernate trên các service thử nghiệm. Gọi lần lượt các API sau với token STAFF sau khi chạy luồng PO của Newman. Đếm câu SQL trong log của service sở hữu dữ liệu trong khoảng từng request. Dữ liệu ở bước này là seed và các thay đổi từ Newman. Benchmark ở các mục sau chạy SQL đại diện trên bảng tạm.

| GET qua Gateway | Số bản ghi trang / tổng | SQL | Cách tải |
|---|---:|---:|---|
| `/api/purchase-orders?status=PENDING&size=2` | 2 / 5 | 2 | Phân trang PO trong subquery, LEFT JOIN item, COUNT theo status |
| `/api/purchase-orders?size=10` | 10 / 15 | 2 | Phân trang PO trước khi JOIN, COUNT toàn bảng |
| `/api/inventory-lots?size=5` | 5 / 13 | 2 | CASE đưa hạn NULL xuống cuối, COUNT |
| `/api/stock-movements?size=5` | 5 / 14 | 2 | INNER JOIN lô theo khóa chính, COUNT |

Không thấy truy vấn riêng cho từng item hoặc từng lô trong bốn lần gọi. Trong EXPLAIN, 20 lần tra khóa chính bên trong một phép JOIN vẫn thuộc một câu SQL. Số truy vấn trên chỉ áp dụng cho các trang đầy đã kiểm tra. Spring Data có thể bỏ COUNT khi trang đầu có ít kết quả hơn kích thước trang.

## 3. Purchasing · Đọc trước và sau khi thêm index

| Phép đo | Median trước | Median sau | p95 trước | p95 sau | Dòng thực đọc tại bước chính |
|---|---:|---:|---:|---:|---|
| `open-99` kho đã nhận hết | 63,212 | 1,644 | 69,206 | 2,535 | 40.000 → 400 |
| `open-12` còn đơn mở | 1,075 | 0,901 | 1,229 | 1,314 | 113 → 1 |
| `warehouse-page` 20 PO mới nhất kho 12, chưa lấy item | 13,630 | 4,676 | 17,227 | 8,071 | 1.988 → 400 |
| `ids` 20 ID PENDING | 1,209 | 0,915 | 1,669 | 2,361 | 20 → 20 |
| `page-with-items` 20 PO PENDING kèm item | 3,503 | 2,825 | 5,221 | 3,297 | 20 PO và 40 item ở cả hai lượt |
| `pending-count` đếm PENDING | 4,577 | 4,524 | 5,559 | 5,304 | 5.658 → 5.658 |

### Kiểm tra điều kiện xóa kho

[PurchaseOrderRepository](../../services/purchasing-service/src/main/java/com/hung/wms/purchaseorder/repository/PurchaseOrderRepository.java) kiểm tra đơn chưa nhận xong bằng điều kiện tương đương sau.

```sql
SELECT id FROM purchase_orders
WHERE warehouse_id = ? AND status <> 'RECEIVED' LIMIT 1;
```

- Sau khi tách service, warehouse_id là ID tham chiếu sang Inventory và không còn foreign key hỗ trợ tra cứu. Khi thiếu index theo kho, `LIMIT 1` chỉ dừng sớm nếu đã tìm được đơn. Kho 99 buộc MySQL đọc toàn bộ 40.000 dòng để kết luận.
- Với index mới, MySQL tìm kho theo cột đầu, kiểm tra status ngay trên index. Secondary index InnoDB chứa khóa chính id nên truy vấn được đáp ứng ngay trên index. Điều kiện khác RECEIVED bao gồm cả RECEIVING. Ở kho 99 MySQL vẫn kiểm tra đủ 400 mục. Số dòng đọc giảm 99%, trung vị nhanh hơn khoảng 38,5 lần.
- Kho 12 có kết quả sớm. p95 thậm chí tăng nhẹ. Không áp dụng mức cải thiện của kho 99 cho mọi request.
- Với danh sách theo kho, trước đó MySQL đọc ngược `idx_purchase_order_created` đến khi đủ 20 dòng phù hợp. Sau đó nó lọc 400 dòng theo kho rồi sắp xếp lấy 20 dòng đầu. Index mới không bảo đảm thứ tự created_at.

### Trang PENDING và chi phí COUNT

```sql
SELECT p.*, i.* FROM (
    SELECT * FROM purchase_orders WHERE status='PENDING'
    ORDER BY created_at DESC LIMIT 20
) p LEFT JOIN purchase_order_items i ON i.purchase_order_id=p.id
ORDER BY p.created_at DESC;
```

Cả hai lượt đều đọc ngược `idx_purchase_order_status_created`, giới hạn 20 PO trước JOIN, rồi tìm item theo purchase_order_id, mỗi vòng 2 dòng × 20 vòng. Quét bảng dẫn xuất 20 dòng trong plan chỉ là bước đọc lại trang vừa tạo. COUNT đọc 5.658 mục của cùng index. Không quy chênh lệch thời gian cho index kho khi plan giữ nguyên. Không cộng hai trung vị để suy ra thời gian API.

## 4. Purchasing · Chi phí ghi

| Lô 500 dòng | Median trước | Median sau | Chênh lệch | p95 trước | p95 sau |
|---|---:|---:|---:|---:|---:|
| INSERT PO mới ở trạng thái PENDING | 23,763 | 30,291 | +27,5% | 36,998 | 34,748 |
| UPDATE 500 PO mới nhất từ PENDING sang RECEIVING | 27,076 | 49,291 | +82,0% | 42,581 | 56,373 |

INSERT phải thêm mục vào index mới. UPDATE thay đổi chính cột status nên phải duy trì cả index theo trạng thái và index theo kho. Lượt đối chiếu cũng ghi nhận median tăng khi INSERT (17,377 → 31,458 ms) và UPDATE (17,019 → 48,833 ms). Biên độ dao động đáng kể. Riêng INSERT có p95 thấp hơn ở lượt đầy đủ, nên chỉ kết luận chiều tăng của trung vị trong hai lượt.

Trong ứng dụng, một lần receive đổi trạng thái từng đơn, kèm khóa, ghi phiếu và gọi HTTP. Không dùng tỷ lệ ở lô 500 PO để dự báo độ trễ một lần receive. Chưa đo dung lượng index trên đĩa hoặc throughput dưới tải hỗn hợp. Nếu workload chủ yếu ghi, nên đo lại trên bản sao dữ liệu thực và thống kê tần suất kiểm tra kho trước khi chốt.

Index đã khai báo trong [PurchaseOrderEntity](../../services/purchasing-service/src/main/java/com/hung/wms/purchaseorder/entity/PurchaseOrderEntity.java). Với schema giữ dữ liệu, kiểm tra index hiện có trước khi áp dụng DDL sau. Benchmark chỉ thực hiện DDL trên bảng tạm.

```sql
SHOW INDEX FROM wms_purchasing.purchase_orders;
CREATE INDEX idx_purchase_order_warehouse_status
    ON wms_purchasing.purchase_orders (warehouse_id, status);
```

## 5. Inventory · Đọc lô và biến động

| Phép đo | Median | p95 | EXPLAIN ANALYZE |
|---|---:|---:|---|
| `lot-lock` tra hai mã lô FOR UPDATE | 1,135 | 1,413 | Range scan trên unique index kho, sản phẩm, mã lô, đọc 2 dòng |
| `fefo-all` 20 lô toàn hệ thống | 71,561 | 78,948 | Quét 40.000 dòng và sắp xếp lấy 20 |
| `fefo` 20 lô theo kho và sản phẩm | 2,425 | 2,926 | Lọc bằng hai cột đầu của unique index rồi sort 40 dòng |
| `movement-page` 20 biến động theo kho và sản phẩm | 3,003 | 3,455 | Đọc ngược index kho, sản phẩm, created_at và 20 lần tra lô bằng PK |
| `movement-all` 20 biến động mới nhất | 1,710 | 1,866 | Đọc ngược idx_stock_movement_created và 20 lần tra lô bằng PK |
| `movement-count` đếm theo kho và sản phẩm | 0,849 | 1,186 | Covering index, 40 mục |
| `movement-count-all` đếm toàn bộ | 14,301 | 16,475 | Count rows, kết quả 40.000 |

Phép đo khóa lô thực hiện trong một transaction không tranh chấp, lặp lại trên cùng hai dòng. Nó chỉ cho biết chi phí tra cứu. Trường hợp nhiều sản phẩm và nhiều mã lô dùng hai tập IN có thể trả nhiều cặp hơn yêu cầu, sau đó Inventory lọc lại.

Với trang biến động không lọc, median COUNT cao gấp khoảng 8,4 lần SELECT lấy trang. Đã chốt giữ `Page` và cơ chế COUNT của Spring Data để duy trì `totalElements` và `totalPages` cho client.

## 6. Thử nghiệm FEFO trên bảng tạm

Hibernate sắp xếp lô không hạn ở cuối bằng biểu thức dưới đây. Index chỉ trên expiry_date có thứ tự NULL khác với thứ tự cần trả.

```sql
ORDER BY CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END, expiry_date
LIMIT 20
```

Để kiểm tra khả năng tái sử dụng SQL hiện tại, script thử thêm cột sinh trên bản sao và giữ cùng danh sách cột SELECT.

```sql
ALTER TABLE bench_lot
    ADD COLUMN no_expiry INT GENERATED ALWAYS AS
        (CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END) STORED,
    ADD INDEX trial_fefo (no_expiry, expiry_date);
```

| Trường hợp | Median | p95 | Kế hoạch |
|---|---:|---:|---|
| CASE, schema hiện tại | 71,561 | 78,948 | Table scan 40.000 dòng + sort |
| CASE, thêm cột và index thử nghiệm | 1,945 | 2,510 | Index scan trial_fefo, 20 dòng |
| ORDER BY no_expiry, expiry_date | 1,692 | 2,030 | Index scan trial_fefo, 20 dòng |

MySQL 8.0.45 nhận ra biểu thức CASE trùng với cột sinh. [Lượt thử với Hibernate và Gateway](fefo.md) đã kiểm tra bind parameter, chi phí ghi, thứ tự khi trùng hạn và hiệu quả ở trang sâu. Index chỉ tồn tại trong môi trường thử nghiệm. Chưa áp dụng vào entity hoặc schema sử dụng thường xuyên.

## 7. Chạy lại và đối chiếu

Dùng Python 3, MySQL 8 local với schema Purchasing và Inventory đã tạo bảng, tài khoản có quyền đọc cấu trúc và tạo bảng tạm. Đặt biến môi trường `MYSQL_USER` nếu dùng tài khoản khác root. Script hỏi mật khẩu trong terminal.

```bash
python -m pip install "PyMySQL[rsa]"
python docs/db/benchmark.py > benchmark-local.txt
```

Mỗi lần chạy dùng kết nối mới. Nếu schema có tên khác, gọi `benchmark(cursor, purchasing, inventory)` với tên tương ứng và kết nối riêng bật autocommit. Đối chiếu các nhãn trước và sau trong [kết quả gốc](../db/benchmark-results.txt). Thời gian thay đổi theo máy, cache và dữ liệu. Ưu tiên kiểm tra index được chọn, số dòng thực đọc, số vòng lặp và số kết quả trước khi so sánh ms.
