# Mốc 5 · Kiểm thử

## Sau khi gộp tồn theo lô ngày 22/12/2026

| Phần kiểm tra | Kết quả |
|---|---|
| Maven | 8 module, 157 test mặc định đạt. Chạy lại Inventory sau khi chuyển truy vấn người tạo ra ngoài GROUP BY |
| MySQL | 32 test đạt gồm Catalog 2, Inventory 13 và Purchasing 17. Kiểm tra nhập đồng thời cùng lô, khác lô, lệch hạn và phân trang tổng theo số nhóm |
| Migration | Dữ liệu mẫu hai bảng, từ chối khi tổng lệch, chạy lại thành công, giữ FK cùng 11 biến động |
| Gateway | 120 request, 199 assertion Newman đạt. Proxy kiểm tra mất kết nối, timeout sau commit, retry và sáu PO cùng lô |
| Phân trang | Đối chiếu 40.014 ID theo FEFO trên 41 trang và 8 trang mẫu với ID giảm dần. API tổng trả đúng 4 nhóm trên hai trang so với SQL |

Các lượt chạy dùng schema MySQL tách riêng. [Chi phí đọc tổng](moc5-query.md) được đo trên bộ dữ liệu khác có 1.000 nhóm.

## Kiểm thử sau khi sửa phân trang FEFO ngày 22/12/2026

| Bộ kiểm thử | Kết quả |
|---|---|
| Maven `clean verify` | 8 module, 157 test đạt, không bỏ qua |
| Profile `mysql-tests` | 31 test MySQL đạt, gồm Catalog 2, Inventory 12 và Purchasing 17. Không tính lại 3 test common-web |
| Newman qua Gateway | 120 request, 199 assertion, 0 lỗi, gồm JWT hết hạn |
| `receipt-failures.mjs` | Đạt cả 3 kịch bản mất kết nối, timeout sau commit và nhận nhiều đơn vào cùng lô |
| [FEFO qua Gateway](moc5-fefo.md) | Thứ tự mặc định khớp danh sách chuẩn trên toàn bộ 40.014 lô |

Lần này dùng proxy để ngắt kết nối giữa Purchasing và Inventory. Sau khi kiểm tra nhận hàng xong mới nạp thêm 40.000 lô để kiểm tra phân trang trên dữ liệu cố định.

## Lần chạy ngày 18/12/2026

**Kết quả.** Tám đơn, mỗi đơn 3 đơn vị, làm tồn tổng và tồn lô tăng đúng 24 đơn vị, phát sinh 8 biến động. Khi phản hồi của Inventory đến muộn, sáu yêu cầu thử lại đồng thời chỉ xác nhận đơn một lần.

## Phạm vi kiểm thử

Môi trường local dùng Java 17, MySQL 8.0.45, Node.js 22 và một tiến trình cho mỗi service. Các ca HTTP đi qua Gateway trên cổng 8080. Bốn schema riêng cho lần chạy API được tạo từ cấu hình UAT và dữ liệu mẫu.

| Bộ kiểm thử | Kết quả |
|---|---|
| Maven `clean verify` | 8 module, 154 test đạt, không bỏ qua |
| Maven `mysql-tests` | 30 test MySQL đạt, gồm Catalog 2, Inventory 11 và Purchasing 17. 3 test common-web chạy lại đã được tính trong bộ mặc định |
| [Postman qua Newman](../postman/wms.postman_collection.json) | 120 request, 199 assertion, 0 lỗi. JWT có hạn 60 giây để chạy cả ca hết hạn |
| [Kiểm thử nhận hàng](../postman/receipt-failures.mjs) | Đạt cả 3 nhóm tình huống trong bảng dưới |

Sau khi thêm [index cho truy vấn kiểm tra kho](moc5-query.md), đã chạy lại 53 test mặc định và 17 test MySQL của Purchasing, toàn bộ Newman và kịch bản nhận hàng. Tất cả đều đạt.

## Kiểm thử lại sau khi rút gọn tham số

Sau [đợt refactor Java](moc5-code.md), đã chạy lại toàn bộ 8 module, 154 test mặc định, 30 test MySQL, 120 request với 199 assertion Newman và ba kịch bản Node bên dưới. Không có lỗi. Test Stock Movement dùng lô đã có tổng 25 để xác nhận chỉ ghi 5 đơn vị của lần nhập. Ca tắt tiến trình Inventory thủ công thuộc lần chạy trước refactor. Lần này script đóng cổng proxy để tạo lỗi kết nối.

### Sau khi gom lệnh nhận PO và thông tin claim

Đã chạy lại `mvnw verify`, profile MySQL và Newman qua Gateway. 154 test mặc định, 30 test MySQL, 120 request và 199 assertion đều đạt. Ba kịch bản Node bên dưới đạt cả trước và sau khi tạo index FEFO trên schema thử nghiệm. Phép thử thứ hai chỉ đối chiếu phần tăng của tồn và biến động vì dữ liệu lô tổng hợp được nạp riêng cho [thí nghiệm phân trang](moc5-fefo.md).

## Mất kết nối, mất xác nhận và nhận đồng thời

Script đăng nhập bằng tài khoản seed `staff`, tạo một mã lô riêng và đối chiếu tồn tổng, tồn lô cùng số biến động qua API sau từng bước. Cột cuối ghi mức tăng lũy kế so với đầu lần chạy.

| Tình huống | Kết quả qua Gateway | Tồn tổng / tồn lô / biến động |
|---|---|---|
| Đóng cổng mà Purchasing dùng để gọi Inventory | Nhận hàng trả 503, PO ở `RECEIVING`, chưa ghi kho. Mở lại cổng rồi gọi `/receive/retry` thành công | +0 / +0 / +0 rồi +3 / +3 / +1 |
| Giữ phản hồi thành công của Inventory 4 giây, quá timeout đọc 3 giây | Purchasing trả 503 và giữ `RECEIVING` trong khi kho đã cộng. Sáu retry đồng thời cho 1 lần xác nhận `RECEIVED` và 5 lỗi 409. Gọi receive lần nữa trả 409 | +6 / +6 / +2 cả trước và sau retry |
| Nhận 6 PO khác nhau cùng lúc vào cùng kho, sản phẩm và lô | Cả 6 đều chuyển sang `RECEIVED` | +24 / +24 / +8 |

**Kiểm tra riêng khi tắt hẳn Inventory.** Với Purchasing gọi trực tiếp cổng 8083, tạo một PO mới rồi dừng tiến trình Inventory. Receive trả 503 và đơn ở `RECEIVING`. Khởi động lại Inventory với `--spring.jpa.hibernate.ddl-auto=validate --spring.sql.init.mode=never` để giữ dữ liệu. Trước retry, số tồn và biến động không đổi, lô mới chưa xuất hiện. Sau retry, đơn ở `RECEIVED`, tồn tăng 3, lô có 3 đơn vị và có thêm 1 biến động. Ca này chạy riêng ngoài script.

## Chạy lại

1. Chuẩn bị cấu hình và schema thử nghiệm theo [README](../README.md). Profile `seed` xóa và tạo lại mọi bảng, chỉ dùng với dữ liệu có thể xóa. Không chạy đồng thời với người khác đang ghi vào cùng kho và sản phẩm.
2. Chạy từ thư mục gốc. Trên Windows dùng `mvnw.cmd`.

   ```bash
   ./mvnw clean verify
   ./mvnw test -pl services/purchasing-service,services/catalog-service,services/inventory-service -am -Pmysql-tests
   ```

3. Khởi động Eureka, Gateway và bốn service theo README. Bật profile `uat,seed` cho bốn service để có dữ liệu mới. Thêm `--jwt.expiration=60s` cho Identity và `--wms.services.inventory-url=http://127.0.0.1:18083` cho Purchasing. Giữ Inventory ở 8083. Với JAR, truyền các tham số sau tên file JAR.
4. Chạy proxy bằng Node.js 22 trong một terminal. Proxy chỉ chuyển tiếp lời gọi từ Purchasing sang Inventory. Gateway vẫn đọc trực tiếp từ Inventory.

   ```bash
   node postman/receipt-failures.mjs --proxy-only
   ```

5. Khi các ứng dụng đã sẵn sàng, chạy Newman ở terminal khác.

   ```bash
   npx newman run postman/wms.postman_collection.json
   ```

6. Dừng proxy bằng Ctrl+C rồi chạy lệnh dưới. Script tự mở và đóng cổng 18083, ghi thêm 8 PO và in ba dòng `PASS` khi các kiểm tra đều đạt.

   ```bash
   node postman/receipt-failures.mjs
   ```

7. Khi script kết thúc, chạy lại proxy nếu tiếp tục dùng Purchasing với cổng 18083. Để trở về cấu hình thường, bỏ tham số ghi đè khi khởi động lại. Để giữ dữ liệu, khởi động lại không kèm profile `seed`.
