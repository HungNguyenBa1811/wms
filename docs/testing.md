# Kiểm thử

Chạy mọi lệnh từ thư mục gốc. Trên Windows dùng `mvnw.cmd` nếu không ở trong Git Bash.

| Bộ test | Kiểm tra gì | Lần chạy gần nhất |
|---|---|---|
| Maven mặc định | Nghiệp vụ, controller, phân quyền, dùng H2 | 31/12/2026, 246 test đạt |
| Maven `mysql-tests` | Khóa và request đồng thời trên MySQL thật | 31/12/2026, 46 test đạt |
| Frontend | Route, biểu mẫu, ngôn ngữ | 31/12/2026, 119 test đạt |
| `receipt-recovery.mjs` | Bốn service thật, mất phản hồi, tắt service | 26/12/2026, đạt |
| Postman và `receipt-failures.mjs` | API qua Gateway | 22/12/2026, 120 request và 3 kịch bản đạt |

## Test Maven và frontend

```bash
./mvnw test
./mvnw test -pl services/purchasing-service,services/catalog-service,services/inventory-service -am -Pmysql-tests
cd frontend && npm test
```

Test MySQL tạo lại bảng trong các schema `*_test`. Thêm `-Dwms.test.schema=<tiền tố>` để dùng bộ schema riêng.

Các test nên đọc trước:

- [ReceiptRecoveryTest](../services/inventory-service/src/test/java/com/hung/wms/concurrency/ReceiptRecoveryTest.java): dừng cưỡng bức một instance Inventory khi đang ghi phiếu, tạo deadlock, rồi kiểm tra kho chỉ cộng một lần.
- [ReceiptRetryTest](../services/purchasing-service/src/test/java/com/hung/wms/purchaseorder/service/ReceiptRetryTest.java): lịch gửi lại và đối soát.
- [CreateRequestConcurrencyTest](../services/purchasing-service/src/test/java/com/hung/wms/concurrency/CreateRequestConcurrencyTest.java): nhiều request tạo đơn cùng khóa đến cùng lúc.

## Khôi phục khi nhận hàng, dùng service thật

[receipt-recovery.mjs](../postman/receipt-recovery.mjs) tự chạy bốn service từ file JAR và đặt một proxy giữa Purchasing và Inventory để tạo lỗi. Cần MySQL ở cổng 3306, không cần Eureka và Gateway. Script dùng các schema `<tiền tố>_*_test`, nên không chạy cùng lúc với test MySQL khi dùng chung tiền tố.

```bash
./mvnw package -DskipTests
node postman/receipt-recovery.mjs
```

Mặc định dùng tài khoản `wms` / `wms` và tiền tố `wms`. Đổi bằng biến môi trường `WMS_DB_USERNAME`, `WMS_DB_PASSWORD`, `WMS_DB_HOST` và `WMS_TEST_SCHEMA`.

| Tình huống | Kết quả |
|---|---|
| Inventory đã commit, kết nối đóng trước khi trả lời | Đơn tự chuyển sang `RECEIVED`, kho cộng một lần |
| Tắt cưỡng bức Purchasing khi còn phiếu đang chờ | Khởi động lại thì các đơn tự hoàn tất, mỗi phiếu cộng một lần |
| Khởi động lại cả bốn service | Dữ liệu còn nguyên |
| Hết 5 lượt gửi lại | `nextRetryAt` là `null`, `ADMIN` đối soát được |
| Phiếu cũ tới sau khi đơn đã nhận lại với lô khác | Kho chỉ ghi phiếu cũ, đối soát trả 409 |

## Postman qua Gateway

1. Chạy đủ sáu tiến trình theo [README](../README.md) với profile `uat,seed`. Profile này xóa và tạo lại mọi bảng.
2. Thêm `--jwt.expiration=60s` cho Identity để chạy cả ca token hết hạn.
3. Chạy collection:

   ```bash
   npx newman run postman/wms.postman_collection.json
   ```

Để chạy thêm `receipt-failures.mjs`, khởi động Purchasing với `--wms.services.inventory-url=http://127.0.0.1:18083`. Trong lúc chạy Newman, giữ proxy bằng `node postman/receipt-failures.mjs --proxy-only`. Dừng proxy rồi chạy `node postman/receipt-failures.mjs`.
