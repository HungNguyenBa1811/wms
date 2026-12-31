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

## Vì sao gửi lại vẫn chỉ cộng kho một lần?

Ví dụ kho có 100 hộp và đơn nhập 10 hộp. Inventory đã ghi thành 110 hộp nhưng phản hồi bị mất. Khi phiếu được gửi lại:

1. Inventory thử chèn một dòng `inventory_receipts` với `order_id` của đơn và một `claim_id` mới sinh cho lần gửi này. Nếu `order_id` đã có, dòng cũ được giữ nguyên.
2. Inventory khóa và đọc lại dòng đó. Nội dung khác phiếu đã lưu thì từ chối.
3. `claim_id` đọc được khác với mã của lần gửi này, nghĩa là lần trước đã cộng kho. Inventory chỉ xác nhận lại và kho vẫn là 110 hộp.

Nếu lần đầu rollback thì dòng phiếu cũng mất theo, nên lần sau cộng kho bình thường.

## Khi nào thử lại?

Đọc `GET /api/purchase-orders/{id}` qua Gateway sau khi mất kết nối hoặc gặp lỗi.

| Trạng thái | Thao tác |
|---|---|
| `PENDING` | Gửi `POST /api/purchase-orders/{id}/receive` kèm lô. Nếu Inventory xác nhận lô trùng số nhưng khác hạn, giao dịch kho rollback và đơn trở về trạng thái này để sửa. |
| `RECEIVING` | Khi còn `nextRetryAt`, hệ thống sẽ [tự gửi lại](../README.md#tự-gửi-lại-phiếu-nhận-hàng). Người nhận ban đầu cũng có thể gọi `POST /api/purchase-orders/{id}/receive/retry` với JWT, không cần body. Không được đổi lô hay thêm dòng hàng. Khi `nextRetryAt` là `null`, `ADMIN` gọi `POST /api/purchase-orders/{id}/receive/reconcile` để đưa đơn về `RECEIVED` hoặc `PENDING` theo đúng những gì Inventory đã ghi. |
| `RECEIVED` | Đơn đã hoàn tất. Gọi nhận tiếp hoặc retry trả 409. |

Khi kiểm tra khôi phục, khởi động lại không kèm profile `seed`. Profile này tạo lại bảng, xóa cả phiếu đang chờ và lịch sử chống cộng trùng.

## Đối soát

Khi hết 5 lượt gửi lại, `ADMIN` gọi đối soát. Purchasing gửi toàn bộ phiếu đang chờ đến `POST /internal/receipts/posted` để Inventory so với phiếu đã ghi.

| Inventory trả lời | Kết quả |
|---|---|
| Đã ghi, nội dung khớp | Đơn thành `RECEIVED` |
| Chưa có phiếu | Đơn về `PENDING` để nhận lại |
| Cùng mã đơn, khác nội dung | 409, giữ `RECEIVING` và cần người kiểm tra |

Kết quả chỉ phản ánh dữ liệu đã tới Inventory. Nếu nghi còn request cũ trên đường truyền, kiểm tra biến động kho theo đơn trước khi nhận lại với lô khác.

## Thử nhanh trên máy

Lịch mặc định mất khoảng 32 phút mới quá hạn. Thêm các tham số dưới khi chạy Purchasing để rút xuống khoảng 2 phút.

```text
--wms.receipt-retry.first-delay=15s
--wms.receipt-retry.max-attempts=3
--wms.receipt-retry.scan-cron=0/5 * * * * ?
```

Tắt Inventory rồi nhận hàng thì API trả 503 và đơn ở `RECEIVING`. Bật lại Inventory, đơn tự chuyển sang `RECEIVED` ở lượt gửi kế tiếp. Các bộ test cho luồng này nằm trong [testing.md](testing.md).
