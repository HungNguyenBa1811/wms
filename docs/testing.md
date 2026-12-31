# Kiểm thử

Chạy mọi lệnh từ thư mục gốc. Trên Windows dùng `mvnw.cmd` nếu không ở trong Git Bash.

| Bộ test | Kiểm tra gì | Lần chạy gần nhất |
|---|---|---|
| Maven | Nghiệp vụ, controller, phân quyền trên H2. Khóa và request đồng thời trên MySQL thật | 31/12/2026, Maven mặc định đạt với 4 role. Bộ MySQL riêng chưa chạy lại sau khi đổi role |
| Frontend | Route, biểu mẫu, ngôn ngữ | 31/12/2026, 123 test đạt |
| `receipt-messaging.mjs` | Cả hệ thống trên Docker, cố tình làm hỏng luồng nhận hàng | 31/12/2026, chạy lại 4 kịch bản với 4 role. Ba kịch bản đầu đạt, poison đạt khi chạy lại sau một lần đối soát trả 409 |
| Postman | API qua Gateway | 31/12/2026, 141 request, 221 assertion, không có lỗi. Kiểm tra hết hạn JWT bỏ qua với cấu hình 10 ngày |

## Kiểm tra phân quyền

Trên bản test đã seed, dùng mật khẩu `staff` cho ba tài khoản mới. Đăng nhập bằng `purchasing` để tạo đơn, chuyển sang `warehouse` để nhận hàng và dùng `manager` để đối soát đơn quá hạn. Kiểm tra quyền quản lý nhân viên bằng `admin`. Đăng nhập lại sau mỗi lần đổi role.

```bash
node postman/receipt-messaging.mjs "happy path" duplicates "expiry mismatch" poison
```

Kịch bản `poison` tạm đổi tên bảng biến động kho của bản test để kiểm tra retry và đối soát. Chỉ chạy trên bản test riêng.

## Test Maven và frontend

```bash
./mvnw test
./mvnw test -pl services/purchasing-service,services/catalog-service,services/inventory-service -am -Pmysql-tests
# Cả hai nhóm trong một lần
./mvnw test -Dsurefire.excludedGroups=
cd frontend && npm test
```

Lệnh đầu chỉ chạy test H2, lệnh thứ hai chỉ chạy test MySQL. Không test nào cần RabbitMQ. Test MySQL tạo lại bảng trong các schema `*_test`. Thêm `-Dwms.test.schema=<tiền tố>` để dùng bộ schema riêng.

Các test nên đọc trước:

- [ReceiptRecoveryTest](../services/inventory-service/src/test/java/com/hung/wms/concurrency/ReceiptRecoveryTest.java): dừng cưỡng bức một instance Inventory khi đang ghi phiếu, tạo deadlock, rồi kiểm tra kho chỉ cộng một lần.
- [MessagingTest](../services/purchasing-service/src/test/java/com/hung/wms/common/messaging/MessagingTest.java): message chỉ gửi sau khi commit, gửi lại khi broker lỗi, message trùng bị bỏ qua.
- [PurchaseOrderReceiptServiceTest](../services/purchasing-service/src/test/java/com/hung/wms/purchaseorder/service/PurchaseOrderReceiptServiceTest.java): nhận, xác nhận, từ chối, gửi lại, đối soát và phiếu tới muộn.
- [ReceiptRequestListenerTest](../services/inventory-service/src/test/java/com/hung/wms/concurrency/ReceiptRequestListenerTest.java): cùng một message hoặc cùng một đơn tới đồng thời, kho chỉ cộng một lần.
- [CreateRequestConcurrencyTest](../services/purchasing-service/src/test/java/com/hung/wms/concurrency/CreateRequestConcurrencyTest.java): nhiều request tạo đơn cùng khóa đến cùng lúc.

## Thử lỗi luồng nhận hàng trên Docker

[receipt-messaging.mjs](../postman/receipt-messaging.mjs) tắt, dừng cưỡng bức và làm hỏng từng phần của hệ thống, rồi kiểm tra từng đơn trong DB. Script chạy trên một bản sao riêng tên `wms-test` với dữ liệu riêng, không đụng tới bản đang dùng. Cần khoảng 3 GB RAM trống, nên dừng bản đang dùng bằng `docker compose stop` nếu máy yếu.

```bash
docker compose build
bash postman/test-stack.sh up       # khoảng 5 phút, bật từng service một
node postman/receipt-messaging.mjs  # khoảng 4 phút, thêm tên kịch bản để chạy riêng
# Tùy chọn mở frontend của bản test tại http://127.0.0.1:18088
docker compose -p wms-test -f compose.yaml -f compose.test.yaml up -d --no-deps --no-build frontend
bash postman/test-stack.sh down     # xóa bản sao và dữ liệu của nó
```

| Kịch bản | Kết quả |
|---|---|
| `happy path` | Đơn `RECEIVED` sau khoảng 0,3 giây |
| `duplicates` | 10 lần bấm cùng lúc và 11 message lặp lại, kho cộng một lần |
| `expiry mismatch` | Đơn về `PENDING` kèm hạn đang có trong kho, sửa rồi nhận được |
| `rabbitmq down` | Vẫn nhận hàng được, Purchasing khởi động lại khi RabbitMQ còn tắt, sau đó tự gửi đủ |
| `inventory down` | Message chờ trong hàng đợi, còn nguyên sau khi RabbitMQ khởi động lại |
| `killed while working` | Dừng cưỡng bức cả Purchasing và Inventory khi mới xong 25 trong 40 đơn. Bật lại thì đủ 40, mỗi đơn cộng một lần |
| `poison` | Inventory lỗi liên tục, message vào `wms.dead-letters`, đơn được gửi lại hoặc đối soát |
| `late message` | Message cũ tới sau khi đơn đã mở lại, kho vẫn chỉ cộng một lần |
| `broken message` | Message sai định dạng bị tách ra, đơn sau vẫn chạy |
| `load` | 100 đơn vào cùng một lô, xong hết trong 5,5 giây và tổng đúng |

Cuối lượt, script kiểm tra mọi đơn đã nhận có đúng một biến động, mọi lô khớp tổng biến động và không còn message chưa gửi. Bản sao này rút ngắn thời gian thử lại và thời gian chờ trong [compose.test.yaml](../compose.test.yaml). Thời gian đo trên máy cá nhân.

## Postman qua Gateway

Collection cần dữ liệu vừa nạp bằng profile `seed`. Cách nhanh nhất là dùng bản sao ở trên, ngay sau lệnh `up`.

```bash
npx newman run postman/wms.postman_collection.json --env-var baseUrl=http://127.0.0.1:18080
```

Khi chạy local, bỏ `--env-var`. Thêm `--jwt.expiration=60s` cho Identity để chạy cả ca token hết hạn.
