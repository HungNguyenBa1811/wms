# Kịch bản demo WMS

Đã chạy thử toàn bộ qua Gateway ngày 25/12/2026, khoảng 5 phút kể cả thời gian khởi động. Các số lượng bên dưới là kết quả thật của lần chạy đó.

## Chuẩn bị

Đầu buổi demo, khởi động bốn service có DB với `"--spring.profiles.active=uat,seed"` để tạo lại bảng và nạp dữ liệu mẫu.

```bash
./mvnw package -DskipTests
```

Mỗi lệnh một terminal, theo thứ tự:

```bash
java -jar discovery-server/target/discovery-server-0.0.1-SNAPSHOT.jar
java -jar services/identity-service/target/identity-service-0.0.1-SNAPSHOT.jar "--spring.profiles.active=uat,seed"
java -jar services/catalog-service/target/catalog-service-0.0.1-SNAPSHOT.jar "--spring.profiles.active=uat,seed"
java -jar services/inventory-service/target/inventory-service-0.0.1-SNAPSHOT.jar "--spring.profiles.active=uat,seed"
java -jar services/purchasing-service/target/purchasing-service-0.0.1-SNAPSHOT.jar "--spring.profiles.active=uat,seed" "--wms.receipt-retry.first-delay=15s" "--wms.receipt-retry.max-attempts=3" "--wms.receipt-retry.scan-cron=0/5 * * * * ?"
java -jar api-gateway/target/api-gateway-0.0.1-SNAPSHOT.jar
```

Purchasing dùng lịch gửi lại rút ngắn để không phải chờ 32 phút. Với tham số trên, phiếu được gửi lại sau khoảng 15, 45 và 105 giây, quá hạn sau khoảng 2 phút.

Mở `http://localhost:8761` và chờ đủ năm ứng dụng đăng ký. Mọi request gọi qua `http://localhost:8080/api` bằng Postman. Đăng nhập hai tài khoản `admin` / `12345678` và `staff` / `staff`.

## 1. Phân quyền và dữ liệu nền

1. `STAFF` gọi `POST /warehouses`: 403.
2. `ADMIN` tạo kho `WH-DEMO` và sản phẩm `MILK-1L`. Dùng kho và sản phẩm mới để tồn bắt đầu từ 0.

## 2. Nhập hai lô và FEFO

`STAFF` tạo và nhận hai PO cho cùng kho, cùng sản phẩm.

| PO | Số lượng | Số lô nhập | Hạn |
|---|---:|---|---|
| 1 | 40 | `LOT-A` | 30/06/2027 |
| 2 | 60 | `lot-b` | 31/03/2027 |

- `GET /inventory`: một dòng, tổng 100.
- `GET /inventory-lots`: `LOT-B` đứng trước `LOT-A` vì hết hạn sớm hơn. Số lô gõ chữ thường được lưu thành chữ hoa.
- `GET /stock-movements`: hai biến động.

## 3. Sai hạn của lô và nhận trùng

1. PO 3 nhập 5 đơn vị vào `LOT-A` với hạn 31/07/2027: 409. PO về `PENDING`, tổng vẫn 100, vẫn hai biến động.
2. Nhận lại với hạn đúng: `LOT-A` lên 45, tổng 105.
3. Nhận PO 3 lần nữa: 409, số lượng giữ nguyên.

## 4. Inventory tắt, hệ thống tự gửi lại

1. Tạo PO 4 với 7 đơn vị. Dừng Inventory, rồi nhận hàng vào `LOT-C`: 503.
2. `GET /purchase-orders/{id}`: `RECEIVING`, có `lastError` và `nextRetryAt`.
3. Bật lại Inventory, không kèm profile `seed` để giữ dữ liệu.

   ```bash
   java -jar services/inventory-service/target/inventory-service-0.0.1-SNAPSHOT.jar
   ```

4. Không bấm gì thêm. PO tự chuyển sang `RECEIVED`, tổng 112, chỉ thêm một biến động.

Inventory cần khởi động xong trước lần gửi thứ ba. Nếu máy chậm và PO đã quá hạn, dùng cách đối soát ở phần 5.

## 5. PO quá hạn và đối soát

1. Tạo PO 5 với 9 đơn vị. Dừng Inventory rồi nhận hàng vào `LOT-SAI`: 503.
2. `ADMIN` gọi ngay `POST /purchase-orders/{id}/receive/reconcile`: 409 vì phiếu còn đang được gửi.
3. Chờ khoảng 2 phút đến khi `nextRetryAt` là `null`. PO vẫn ở `RECEIVING`.
4. Bật lại Inventory như phần 4. `STAFF` gọi đối soát: 403. `ADMIN` gọi: 200, PO về `PENDING` vì Inventory chưa ghi phiếu.
5. Nhận lại vào `LOT-D`: `RECEIVED`, tổng 121, năm biến động.

## 6. Báo cáo ngày

`ADMIN` gọi `POST /reports/daily-inbound?date=<hôm nay>`, rồi `GET /reports/daily-inbound?from=<hôm nay>&to=<hôm nay>` và lọc theo kho. Kết quả có một dòng, tổng 121 từ năm biến động. Bình thường Quartz tạo báo cáo của hôm trước lúc 01:00.

## Câu hỏi cho mentor

1. Nhà cung cấp giao thiếu thì đóng PO với số thực nhận, hay chờ giao bù? Hiện một PO được nhận đủ đúng một lần.
2. Yêu cầu timeout có gồm thời gian tối đa một PO chờ xác nhận và thời gian chờ khóa DB không?
3. "Danh bạ service" là Eureka, hay cần tra cứu cả quan hệ phụ thuộc giữa các service?
