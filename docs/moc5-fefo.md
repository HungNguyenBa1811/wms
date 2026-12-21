# FEFO · Phân trang và chi phí index ngày 18/12/2026

**Kết luận ưu tiên là bảo đảm thứ tự khi trùng hạn.** Với dữ liệu cố định, ba trang đầu qua Gateway trả 60 dòng nhưng chỉ có 37 ID lô khác nhau. Khi thêm ID tăng dần sau hạn sử dụng, có đủ 60 ID và cả 8 trang kiểm tra khớp với danh sách chuẩn. Có thể thử ngay bằng API hiện tại.

```http
GET /api/inventory-lots?page=0&size=20&sort=expiryDate,asc&sort=id,asc
```

Giữ cùng hai tham số sort khi đổi page. API tiếp tục dùng `Page`, có `totalElements` và `totalPages`. Chưa đổi thứ tự mặc định hoặc schema ứng dụng.

[Script MySQL](db/fefo.py) · [SQL và mẫu đo trên bảng tạm](db/fefo-results.txt) · [SQL Hibernate, kế hoạch và mẫu đo qua Gateway](db/fefo-gateway.txt)

## 1. Vì sao có lô xuất hiện ở hai trang?

FEFO đưa lô có hạn gần nhất lên đầu và đẩy lô không hạn xuống cuối. Nhiều dòng có cùng hạn hoặc đều NULL nên MySQL có thể trả nhóm này theo thứ tự khác nhau khi LIMIT và OFFSET thay đổi. Không cần có giao dịch ghi đồng thời để tái hiện lỗi.

```sql
ORDER BY CASE WHEN expiry_date IS NULL THEN 1 ELSE 0 END,
         expiry_date ASC, id ASC
```

ID là khóa chính duy nhất. Với cùng dữ liệu, biểu thức trên xác định thứ tự của từng lô. Nếu client cung cấp thêm sort theo quantity, nên đặt ID sau các tiêu chí của client và tránh thêm lại khi đã có ID. Khi có thêm hoặc xóa lô giữa hai lần đọc, phân trang theo OFFSET vẫn có thể dịch chuyển.

| Nguồn | Trước index, chỉ hạn | Trước index, hạn + ID | Có index, chỉ hạn | Có index, hạn + ID |
|---|---:|---:|---:|---:|
| Bảng tạm, số ID khác nhau / 60 | 38 | 60 | 60 | 60 |
| API thực, số ID khác nhau / 60 | 37 | 60 | 60 | 60 |

Kết quả 60/60 khi chỉ sắp theo hạn sau khi thêm index phụ thuộc kế hoạch thực thi. Thêm index không bảo đảm thứ tự của các dòng bằng nhau trong SQL.

## 2. Thử qua Gateway và Hibernate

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

Trung vị tăng 34,2% khi tạo lô, 9,0% khi cộng lô cũ và 19,5% khi đổi hạn. Thay hạn chỉ là phép thử chi phí duy trì index. Nghiệp vụ receive vẫn từ chối nhập lô có hạn khác. Mỗi lô ghi chạy trong giao dịch riêng rồi rollback ngoài thời gian đo. Mẫu không gồm commit, chi phí FK hay tranh chấp khóa. Không ngoại suy trực tiếp sang thời gian nhận một PO. Ba kịch bản [kiểm thử nhận hàng](moc5-test.md) đều đạt trên schema thử nghiệm trước và sau index.

## 4. Quyết định và cách chạy lại

- Đã chốt giữ Page và COUNT. Đề xuất ưu tiên thêm ID cuối thứ tự FEFO mặc định để sửa lỗi trùng trang ngay cả khi chưa thêm index.
- Chỉ nên triển khai index sau khi cân nhắc tần suất xem trang đầu toàn hệ thống so với nhập lô. Chưa đo tải hỗn hợp hoặc dung lượng phát sinh trên dữ liệu thật. Không thấy cải thiện ở trang sâu trong lượt đo này.
- Để lặp lại phần bảng tạm, dùng MySQL local có bảng `inventory_lots` với schema ban đầu. Đặt `MYSQL_USER` và `MYSQL_DATABASE` nếu khác root và wms_inventory. Script hỏi mật khẩu, chỉ ghi vào bảng tạm của kết nối. Để kiểm tra qua Gateway cần schema thử nghiệm riêng vì ứng dụng không thấy bảng tạm của kết nối khác.

```bash
python -m pip install "PyMySQL[rsa]"
python docs/db/fefo.py
```
