# Kiến trúc WMS

WMS có bốn service nghiệp vụ đứng sau API Gateway. Mỗi service sở hữu một schema MySQL riêng và chỉ đọc schema của mình. Cần dữ liệu của service khác để trả lời ngay thì gọi API nội bộ, cần service khác làm một việc thì gửi message qua RabbitMQ.

```text
Trình duyệt -> Gateway -> Identity    (tài khoản, ký JWT)
                       -> Catalog     (danh mục, sản phẩm)
                       -> Purchasing  (nhà cung cấp, đơn mua)
                       -> Inventory   (kho, lô, biến động, báo cáo)
```

| Service | Schema | Bảng sở hữu |
|---|---|---|
| Identity | `wms_identity` | `users` |
| Catalog | `wms_catalog` | `categories`, `products` |
| Purchasing | `wms_purchasing` | `suppliers`, `purchase_orders`, `purchase_order_items`, `order_references`, `create_requests` |
| Inventory | `wms_inventory` | `warehouses`, `inventory`, `stock_movements`, `inventory_receipts`, `daily_inbound_reports` |

Purchasing và Inventory còn có `outbox_messages`, `processed_messages` và các bảng `QRTZ_*` của Quartz. Xem [sơ đồ DB](db/schema-current.dbml) để biết cột, khóa và index. Cổng và cách chạy nằm trong [README](../README.md).

## Gọi giữa các service

[ServiceClient](../libs/common-web/src/main/java/com/hung/wms/common/client/ServiceClient.java) gọi REST theo tên trong Eureka và chuyển tiếp JWT của người dùng. Chờ kết nối tối đa 1 giây, chờ đọc tối đa 3 giây. Gateway chờ đọc 6 giây. Quá hạn hoặc không có instance nào thì trả 503.

| Bên gọi | Bên nhận | Để làm gì |
|---|---|---|
| Purchasing | Catalog | Kiểm tra sản phẩm còn hoạt động khi tạo đơn hoặc thêm item |
| Purchasing | Inventory | Kiểm tra kho khi tạo đơn, hỏi phiếu đã ghi chưa khi đối soát |
| Catalog | Purchasing, rồi Inventory | Trước khi xóa sản phẩm: còn đơn mở, còn tồn không |
| Inventory | Purchasing | Trước khi xóa kho: còn đơn mở không |

- Gateway không có route tới `/internal/**`.
- `GET /internal/receipts/{orderId}` dành cho `ADMIN` và `MANAGER`.
- Các ID của service khác chỉ lưu dạng chuỗi, không có khóa ngoại xuyên schema.

## Gửi việc cho service khác qua RabbitMQ

Phần dùng chung nằm trong [common-messaging](../libs/common-messaging/src/main/java/com/hung/wms/common/messaging). Service nào thêm thư viện này đều có sẵn outbox, inbox, gửi lại và hàng đợi lỗi, nên các luồng mới xử lý giống nhau.

| Message | Bên gửi | Bên nhận |
|---|---|---|
| `receipt.requested` | Purchasing | Inventory |
| `receipt.posted`, `receipt.rejected` | Inventory | Purchasing |

Thêm một luồng mới cần ba việc:

1. Bên gửi gọi `outbox.add("order.cancelled", payload)` trong transaction nghiệp vụ. Gọi ngoài transaction thì báo lỗi ngay.
2. Bên nhận khai báo hàng đợi bằng `MessageQueues.forType("inventory.order-cancelled", "order.cancelled")`.
3. Bên nhận viết một hàm `@RabbitListener` và làm việc trong `inbox.process(message, Payload.class, payload -> ...)`. Message trùng bị bỏ qua, exception thì rollback và thử lại.

- Outbox bảo đảm message được gửi ít nhất một lần. Thứ tự giữa các message không được bảo đảm.
- Bên nhận thử lại 8 lần trong khoảng 5 phút, sau đó message vào `wms.dead-letters`.
- Message đã gửi và lịch sử chống trùng được giữ 30 ngày rồi xóa lúc 3 giờ 30 sáng.
- Service nhận tin message vì chỉ tài khoản RabbitMQ của hệ thống gửi được. Người thực hiện nằm trong nội dung message, do Purchasing lấy từ JWT.
- Cấu hình nằm ở [messaging.yaml](../libs/common-messaging/src/main/resources/messaging.yaml). Luồng nhận hàng cụ thể nằm trong [receive-po.md](receive-po.md).

## Tạo đơn trong lúc người khác xóa sản phẩm hoặc kho

Hai dữ liệu nằm ở hai service nên không khóa chung được. [OrderReferenceService](../services/purchasing-service/src/main/java/com/hung/wms/purchaseorder/service/impl/OrderReferenceServiceImpl.java) ghi các ID đang dùng vào `order_references` và commit trước khi kiểm tra.

- Tạo đơn trước: lệnh xóa hỏi Purchasing, thấy ID đang dùng và trả 409.
- Xóa trước: bên xóa đang khóa dòng, lệnh tạo đơn chờ xóa xong rồi nhận 404.
- Service chết giữa chừng: dòng còn sót hết hiệu lực sau 5 phút.

Khi xóa sản phẩm phải hỏi Purchasing trước, Inventory sau. Đơn chỉ chuyển sang `RECEIVED` khi kho đã ghi xong, nên hỏi theo thứ tự này không bỏ sót hàng vừa nhập.

## Lỗi được xử lý ở đâu

Mọi lỗi trả về cùng cấu trúc `ErrorResponse`.

| Tầng | Lỗi | Class |
|---|---|---|
| Gateway | Service phía sau không trả lời (503) | [DownstreamExceptionHandler](../api-gateway/src/main/java/com/hung/wms/gateway/exception/DownstreamExceptionHandler.java) |
| Security, ở cả Gateway và service | Thiếu token (401), không đủ quyền (403) | [SecurityErrorHandler](../libs/common-web/src/main/java/com/hung/wms/common/exception/handler/SecurityErrorHandler.java) |
| Validation | Body hoặc tham số sai (400) | [GlobalExceptionHandler](../libs/common-web/src/main/java/com/hung/wms/common/exception/handler/GlobalExceptionHandler.java) |
| Nghiệp vụ và DB | `AppException` và các lớp con (400, 404, 409) | `GlobalExceptionHandler` |
| Gọi service khác | Mất kết nối, timeout (503) | `ServiceClient` ném `AppException`, `GlobalExceptionHandler` trả về |

Gateway và Security cần handler riêng vì lỗi ở đó không đi tới `GlobalExceptionHandler`.

## Quá trình tách từ monolith

Hệ thống ban đầu là một ứng dụng dùng chung schema `wms`. Các nhóm nghiệp vụ được tách lần lượt theo Strangler Fig: tách xong nhóm nào thì Gateway chuyển route của nhóm đó, client vẫn dùng URL cũ.

| Ngày | Việc đã làm |
|---|---|
| 15/12/2026 | Chuyển sang Maven multi-module, tách Identity, thêm Gateway |
| 17/12/2026 | Tách Catalog rồi Inventory |
| 18/12/2026 | Tách Purchasing, bỏ module monolith |
| 22/12/2026 | Gộp tồn kho về một bảng theo lô, tổng tính khi đọc |
| 24-25/12/2026 | Thêm Eureka, báo cáo ngày và tự gửi lại phiếu bằng Quartz |
| 26-28/12/2026 | Thêm báo cáo, hai ngôn ngữ và giao diện web |
| 29-31/12/2026 | Chống tạo trùng khi gửi lại request |
| 31/12/2026 | Nhận hàng qua RabbitMQ với outbox và inbox, bỏ job gửi lại phiếu |
