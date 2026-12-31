# Nhận hàng giữa Purchasing và Inventory

Một PO hiện được nhận toàn bộ đúng một lần. Vì thế mã đơn `orderId` cũng là mã phiếu nhận. Nếu sau này cho phép nhận từng phần, mỗi lần nhận cần một mã riêng.

## Vì sao lưu phiếu trước khi gọi Inventory?

Khi mất kết nối, Purchasing có thể không biết Inventory đã cộng kho hay chưa. Nếu đưa đơn về `PENDING` ngay, người dùng có thể đổi lô rồi gửi một phiếu khác cho chính đơn đã cộng kho.

| Cách xử lý | Khi Inventory đã ghi kho nhưng Purchasing gặp lỗi |
|---|---|
| Bọc lời gọi HTTP trong `@Transactional` của Purchasing | Rollback chỉ tác động lên đơn. Kho đã thay đổi và khóa PO còn bị giữ trong lúc chờ mạng. |
| Lưu phiếu, gọi REST và cho thử lại cùng mã | Purchasing giữ phiếu ở `RECEIVING`. Inventory nhận diện phiếu cũ và trả lại xác nhận. Job tự gửi lại 5 lần, người nhận cũng có thể tự thử lại. |
| Ghi sự kiện bằng transactional outbox và xử lý bất đồng bộ | Có thể tự gửi lại sau sự cố. Cần tiến trình chuyển sự kiện, cơ chế chống xử lý trùng và theo dõi xác nhận. |
| Saga có bước bù trừ | Cần thêm nghiệp vụ đảo biến động, kể cả trường hợp hàng đã được sử dụng. Hiện WMS chỉ cần hoàn tất phiếu đã nhận. |

WMS dùng REST với phiếu đã lưu. Trong khoảng thời gian từ lúc kho ghi thành công đến lúc PO được xác nhận, tồn kho mới có thể đã hiển thị trong khi đơn vẫn ở `RECEIVING`.

## Ba giao dịch cục bộ

1. [Purchasing](../services/purchasing-service/src/main/java/com/hung/wms/purchaseorder/service/impl/PurchaseOrderServiceImpl.java) khóa đơn, kiểm tra từng lô, lấy số lượng từ PO và người nhận từ JWT. Service lưu phiếu vào `pending_receipt`, chuyển sang `RECEIVING` rồi commit. Lúc gọi Inventory, Purchasing đã nhả khóa.
2. [Inventory](../services/inventory-service/src/main/java/com/hung/wms/inventory/service/impl/InboundReceiptServiceImpl.java) nhận `POST /internal/receipts`. Khóa chính `inventory_receipts.order_id` giúp phân biệt phiếu mới và phiếu gửi lại. Phiếu mới, tồn theo lô và biến động được ghi cùng giao dịch. API tính tổng từ các lô trong `inventory` theo kho và sản phẩm. Nếu phiếu đã tồn tại và nội dung khớp, Inventory chỉ xác nhận lại. Nếu nội dung khác, Inventory từ chối.
3. Purchasing kiểm tra mã xác nhận, khóa lại PO và đối chiếu phiếu. Khi khớp, service ghi người nhận, thời điểm, trạng thái `RECEIVED` và xóa phiếu tạm.

## Khi nào thử lại?

Đọc `GET /api/purchase-orders/{id}` qua Gateway sau khi mất kết nối hoặc gặp lỗi.

| Trạng thái | Thao tác |
|---|---|
| `PENDING` | Gửi `POST /api/purchase-orders/{id}/receive` kèm lô. Nếu Inventory xác nhận lô trùng số nhưng khác hạn, giao dịch kho rollback và đơn trở về trạng thái này để sửa. |
| `RECEIVING` | Khi còn `nextRetryAt`, hệ thống sẽ [tự gửi lại](../README.md#tự-gửi-lại-phiếu-nhận-hàng). Người nhận ban đầu cũng có thể gọi `POST /api/purchase-orders/{id}/receive/retry` với JWT, không cần body. Không được đổi lô hay thêm dòng hàng. Khi `nextRetryAt` là `null`, `ADMIN` gọi `POST /api/purchase-orders/{id}/receive/reconcile` để đưa đơn về `RECEIVED` hoặc `PENDING` theo đúng những gì Inventory đã ghi. |
| `RECEIVED` | Đơn đã hoàn tất. Gọi nhận tiếp hoặc retry trả 409. |

Khi kiểm tra khôi phục, khởi động lại không kèm profile `seed`. Profile này tạo lại bảng, xóa cả phiếu đang chờ và lịch sử chống cộng trùng.

## Kiểm tra khóa và khôi phục trên MySQL

Chạy từ thư mục gốc bằng PowerShell. Chọn tiền tố schema riêng vì JVM chạy test sẽ tạo lại các bảng trong schema test.

```powershell
.\mvnw.cmd test -pl 'services/purchasing-service,services/inventory-service' -am -Pmysql-tests '-Dwms.test.schema=wms_receive_check'
.\mvnw.cmd test -pl services/purchasing-service -am '-Dtest=ReceiptRetryTest' '-Dsurefire.failIfNoSpecifiedTests=false'
```

- Purchasing đọc danh sách ID đến hạn trước. Mỗi worker khóa lại từng PO, kiểm tra trạng thái và thời hạn rồi ghi lịch tiếp theo trong cùng transaction. Khi nhận phản hồi, Purchasing lấy khóa mới và đối chiếu phiếu đang chờ trước khi cập nhật.
- [ReceiptRecoveryTest](../services/inventory-service/src/test/java/com/hung/wms/concurrency/ReceiptRecoveryTest.java) chạy hai JVM Inventory dùng chung MySQL ở tầng service. JVM con commit một phiếu và giữ phiếu thứ hai sau khi flush. JVM chính gửi lại phiếu đầu, cho bốn request chờ phiếu thứ hai rồi dừng cưỡng bức JVM con. Test kiểm tra mỗi phiếu chỉ cộng 7 đơn vị và tạo một biến động, kể cả sau khi gửi lại các request gặp lỗi MySQL 1213.
- Một test khác chủ động khóa hai phiếu theo thứ tự ngược nhau để tạo deadlock. Test kiểm tra transaction bị MySQL hủy không để lại phiếu, tồn hoặc biến động, sau đó gửi lại trong transaction mới. Các lần gửi lại trong test này do test gọi trực tiếp. [ReceiptRetryTest](../services/purchasing-service/src/test/java/com/hung/wms/purchaseorder/service/ReceiptRetryTest.java) kiểm tra riêng lịch gửi lại và đối soát với Inventory giả lập.

Khi đối soát, Purchasing gửi toàn bộ phiếu đang chờ đến `POST /internal/receipts/posted`. Inventory đối chiếu theo cùng quy tắc với lúc nhận hàng. Nếu cùng mã đơn nhưng khác nội dung, API trả 409 và giữ nguyên `RECEIVING` cùng phiếu đang chờ. Admin cần kiểm tra phiếu và biến động kho theo đơn.

Kết quả đối soát chỉ phản ánh dữ liệu đã tới Inventory. Nếu một request cũ còn trên đường truyền khi Inventory trả về chưa có phiếu, khóa dòng không ngăn được nó tới sau đó. Khi nghi ngờ tình huống này, kiểm tra lại phiếu và biến động theo đơn trước khi nhập với lô khác.

## Kiểm tra hai service thật trên MySQL

[receipt-recovery.mjs](../postman/receipt-recovery.mjs) tự chạy Identity, Catalog, Inventory và Purchasing từ file JAR, đặt một proxy giữa Purchasing và Inventory để tạo lỗi. Lịch gửi lại giữ nguyên quy luật nhưng tính bằng phần giây. Cần MySQL ở cổng 3306, không cần Eureka và Gateway. Bảng trong bốn schema `<tiền tố>_*_test` được tạo lại, nên không chạy cùng lúc với test MySQL khi dùng chung tiền tố.

```bash
./mvnw package -DskipTests
node postman/receipt-recovery.mjs
```

Mặc định dùng tài khoản `wms` / `wms` và tiền tố `wms`. Đổi bằng biến môi trường `WMS_DB_USERNAME`, `WMS_DB_PASSWORD`, `WMS_DB_HOST` và `WMS_TEST_SCHEMA`.

| Tình huống | Kết quả ngày 26/12/2026 |
|---|---|
| Inventory đã commit, kết nối đóng trước khi trả lời | Đơn ở `RECEIVING`, tự chuyển sang `RECEIVED`, kho cộng một lần |
| Tắt cưỡng bức Purchasing khi một phiếu chưa tới Inventory và một phiếu đã ghi kho | Sau khi khởi động lại, cả hai đơn tự hoàn tất, mỗi phiếu cộng một lần |
| Khởi động lại cả bốn service với cấu hình mặc định | Số sản phẩm, lô, biến động, đơn và tài khoản đăng nhập còn nguyên |
| Hết 5 lượt gửi lại | `nextRetryAt` là `null`. Trước đó đối soát trả 409, `STAFF` đối soát bị 403 |
| `ADMIN` đối soát | Phiếu đã ghi kho về `RECEIVED`. Phiếu chưa tới về `PENDING` và nhận lại được với lô khác |
| Phiếu cũ tới sau khi đối soát, đơn đã được nhận lại với lô khác | Kho chỉ ghi phiếu cũ. Đối soát trả 409, đơn giữ `RECEIVING` để kiểm tra bằng tay |

Ở tình huống cuối, `lastError` của đơn vẫn ghi `Inventory service is unavailable` dù Inventory đã trả 409. Chỉ lần đối soát mới nêu đúng nguyên nhân.
