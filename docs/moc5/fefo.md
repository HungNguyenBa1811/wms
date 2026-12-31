# FEFO · Phân trang và chi phí index ngày 18/12/2026

**Cập nhật 22/12/2026.** Khi sắp xếp theo hạn, Inventory tự thêm `id ASC` sau các tiêu chí của client nếu chưa có `id`. Lô không hạn vẫn xếp cuối. Với dữ liệu cố định, hai yêu cầu dưới đây cho cùng thứ tự.

```http
GET /api/inventory-lots?page=0&size=20
GET /api/inventory-lots?page=0&size=20&sort=expiryDate,asc&sort=id,asc
```

[Test MySQL ngày 22/12](../../services/inventory-service/src/test/java/com/hung/wms/concurrency/InventoryLotPaginationTest.java) gọi service chỉ với `expiryDate ASC`. Chín lô gồm bốn lô cùng hạn, một lô hạn muộn hơn và bốn lô không hạn. Cả năm trang cỡ hai đều báo đúng tổng số lô và số trang. Ghép các trang cho đúng chín ID theo thứ tự chuẩn.

Trong thử nghiệm ngày 18/12 trước khi sửa, ba trang đầu qua Gateway trả 60 dòng nhưng chỉ có 37 ID lô khác nhau. Khi thêm ID tăng dần sau hạn sử dụng, có đủ 60 ID và cả 8 trang kiểm tra khớp với danh sách chuẩn. API tiếp tục dùng `Page`, có `totalElements` và `totalPages`. Schema ứng dụng giữ nguyên.

[Script MySQL](../db/fefo.py) · [SQL và mẫu đo trên bảng tạm](../db/fefo-results.txt) · [SQL Hibernate, kế hoạch và mẫu đo qua Gateway](../db/fefo-gateway.txt)

## Kiểm chứng qua Gateway ngày 22/12 sau khi sửa

Trên schema thử nghiệm riêng không có index FEFO, lấy ID và hạn từ MySQL rồi sắp độc lập theo nhóm có hạn trước, ngày tăng dần và ID. Trong 40.014 lô có 26.667 lô có hạn và 13.347 lô không hạn. Không ghi thêm dữ liệu trong lúc đọc.

- Gọi API không truyền sort, mỗi trang 20 lô. Ba trang đầu có 60 ID khác nhau. Các trang 0, 1, 2, 1000, 1332, 1333, 1334 và 2000 khớp từng ID với danh sách chuẩn, kể cả trang chuyển sang nhóm không hạn và trang cuối.
- Lặp lại 8 trang với `sort=expiryDate,asc&sort=id,desc`. Cả 154 dòng khớp danh sách chuẩn dùng ID giảm dần trong từng nhóm cùng hạn.
- Duyệt toàn bộ 41 trang với `size=1000` và thứ tự mặc định. Cả 40.014 ID đều đúng vị trí, không trùng và không thiếu. Các phản hồi đều trả đúng số trang, tổng số lô, cỡ trang và trang hiện tại.

## 1. Vì sao có lô xuất hiện ở hai trang?

FEFO đưa lô có hạn gần nhất lên đầu và đẩy lô không hạn xuống cuối. Nhiều dòng có cùng hạn hoặc đều NULL nên MySQL có thể trả nhóm này theo thứ tự khác nhau khi LIMIT và OFFSET thay đổi. Không cần có giao dịch ghi đồng thời để tái hiện lỗi.

```sql
ORDER BY CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END,
         expiry_date ASC, id ASC
```

ID là khóa chính duy nhất. Với cùng dữ liệu, biểu thức trên xác định thứ tự của từng lô. Nếu client truyền thêm `quantity DESC` sau hạn, service xếp theo hạn, số lượng giảm dần rồi ID tăng dần. Nếu client đã truyền `id DESC`, service giữ nguyên chiều và vị trí của ID. Khi có thêm hoặc xóa lô giữa hai lần đọc, phân trang theo OFFSET vẫn có thể dịch chuyển.

| Nguồn | Trước index, chỉ hạn | Trước index, hạn + ID | Có index, chỉ hạn | Có index, hạn + ID |
|---|---:|---:|---:|---:|
| Bảng tạm, số ID khác nhau / 60 | 38 | 60 | 60 | 60 |
| API thực, số ID khác nhau / 60 | 37 | 60 | 60 | 60 |

Kết quả 60/60 khi chỉ sắp theo hạn sau khi thêm index phụ thuộc kế hoạch thực thi. Thêm index không bảo đảm thứ tự của các dòng bằng nhau trong SQL.

## 2. Thử qua Gateway và Hibernate ngày 18/12 trước khi sửa

Sau Newman và kịch bản retry, nạp thêm 40.000 lô vào schema thử nghiệm riêng. Tổng cộng 40.014 lô, gồm 26.667 lô có hạn và 13.347 lô NULL. Chỉ dùng dữ liệu nạp thêm để kiểm tra danh sách lô. Không dùng để đối chiếu tổng tồn nghiệp vụ. Đã xóa schema sau khi đo.

1. Gọi Gateway 8080 bằng tài khoản STAFF, lấy 20 dòng mỗi trang. So sánh mặc định và URL có hai sort ở trên. Kiểm tra số trang 2.001, tổng 40.014 và số trang hiện tại ở từng response.
2. Đối chiếu thứ tự ID với danh sách độc lập sắp theo nhóm NULL, hạn và ID. Các trang 0, 1, 2, 1000, 1332, 1333, 1334 và 2000 khớp cả trước và sau khi thêm index với hai sort. Trang 1333 có 7 dòng có hạn và 13 dòng NULL. Trang cuối có 14 dòng.
3. Ghi SQL thực từ Hibernate. Chạy lại SELECT qua MySQL PREPARE với `EXPLAIN ANALYZE` và bind offset, size cho trang 0 và trang 1000. Với trang đầu, MySQL chuyển từ quét 40.014 dòng và sort sang đọc 20 mục của `trial_fefo`. Với OFFSET 20.000, cả hai lượt vẫn quét bảng và sort.
4. Mỗi cấu hình chạy 3 lần làm nóng và 21 mẫu trang đầu. Thời gian HTTP gồm kết nối localhost, Gateway, xác thực, service, SQL lấy trang và COUNT, truyền và đọc JSON. Có bật log SQL. Đơn vị ms.

| Trang đầu qua Gateway | Median trước | Median sau | p95 trước | p95 sau |
|---|---:|---:|---:|---:|
| Hạn, NULL cuối | 87,915 | 72,228 | 114,416 | 111,743 |
| Hạn, NULL cuối, ID | 94,260 | 69,679 | 128,564 | 87,612 |

Với thứ tự ổn định, trung vị HTTP giảm khoảng 26,1%. Mỗi request trang đầu vẫn thực thi hai câu SQL. Không thể suy tốc độ HTTP từ riêng thời gian SELECT hoặc quy toàn bộ phần chênh lệch cho COUNT.

## 3. So sánh đọc và ghi trên bảng tạm

MySQL 8.0.45, buffer pool 128 MiB, REPEATABLE READ, một kết nối. Bảng tạm sao chép cột và index từ `inventory_lots`, không có FK. Có 40.000 lô, 13.334 lô NULL, nhiều ngày hết hạn lặp lại. Dùng ID xác định từ số thứ tự để tái hiện. Đo trước rồi sau trên cùng tập dữ liệu. Thay đổi chỉ trên bản sao và schema dành riêng cho thử nghiệm.

```sql
ALTER TABLE trial_lots
    ADD COLUMN no_expiry INT GENERATED ALWAYS AS
        (CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END) STORED,
    ADD INDEX trial_fefo(no_expiry, expiry_date);
```

MySQL nhận ra biểu thức CASE do Hibernate sinh. Index phụ InnoDB có chứa khóa chính ID, nên cả truy vấn có sort ID đều dùng được index ở trang đầu trong thử nghiệm này.

| Câu SQL, ms | Median trước | Median sau | p95 trước | p95 sau |
|---|---:|---:|---:|---:|
| Trang đầu chỉ theo hạn | 73,571 | 1,866 | 78,575 | 2,329 |
| Trang đầu theo hạn và ID | 64,065 | 1,629 | 85,847 | 1,830 |
| Trang 1000 theo hạn và ID | 203,287 | 213,262 | 251,082 | 346,313 |
| COUNT(id) | 18,608 | 17,487 | 19,903 | 19,702 |
| Upsert 500 lô mới | 60,888 | 81,705 | 68,642 | 140,912 |
| Upsert cộng số lượng 500 lô có sẵn | 117,897 | 128,462 | 143,954 | 208,368 |
| Đổi hạn 500 lô | 57,129 | 68,262 | 72,696 | 81,660 |

Trung vị tăng 34,2% khi tạo lô, 9,0% khi cộng lô cũ và 19,5% khi đổi hạn. Thay hạn chỉ là phép thử chi phí duy trì index. Nghiệp vụ receive vẫn từ chối nhập lô có hạn khác. Mỗi lô ghi chạy trong giao dịch riêng rồi rollback ngoài thời gian đo. Mẫu không gồm commit, chi phí FK hay tranh chấp khóa. Không ngoại suy trực tiếp sang thời gian nhận một PO. Ba kịch bản [kiểm thử nhận hàng](test.md) đều đạt trên schema thử nghiệm trước và sau index.

## 4. Quyết định và cách chạy lại

- Giữ Page và COUNT. Thứ tự FEFO mặc định đã có ID ở cuối và không phụ thuộc vào index thử nghiệm.
- Tạm hoãn index FEFO trong mốc 5. Thời gian trung vị qua Gateway ở trang đầu giảm 26,1% nhưng trang sâu vẫn quét bảng. Trong thử nghiệm trên bảng tạm, thời gian tạo lô tăng 34,2%. Đánh giá lại khi chốt thiết kế tồn kho và có số liệu về tần suất đọc, ghi thực tế.
- Để lặp lại phần bảng tạm, dùng MySQL local có bảng `inventory_lots` với schema ban đầu. Đặt `MYSQL_USER` và `MYSQL_DATABASE` nếu khác root và wms_inventory. Script hỏi mật khẩu, chỉ ghi vào bảng tạm của kết nối. Để kiểm tra qua Gateway cần schema thử nghiệm riêng vì ứng dụng không thấy bảng tạm của kết nối khác.

```bash
python -m pip install "PyMySQL[rsa]"
python docs/db/fefo.py
```
