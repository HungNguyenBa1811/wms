# Nhận hàng giữa Purchasing và Inventory

Một PO hiện được nhận toàn bộ đúng một lần. Vì thế mã đơn `orderId` cũng là mã phiếu nhận. Nếu sau này cho phép nhận từng phần, mỗi lần nhận cần một mã riêng.

Purchasing giữ đơn, Inventory giữ kho, mỗi bên một DB. Hai bên không gọi nhau khi nhận hàng mà gửi message qua RabbitMQ.

```text
Purchasing                         RabbitMQ                        Inventory
bấm nhận hàng, trả 202
đơn thành RECEIVING  -- receipt.requested -->  hàng đợi  -->  cộng kho đúng một lần
đơn thành RECEIVED   <-- receipt.posted  ---   hàng đợi  <--  đã ghi phiếu
hoặc về PENDING      <-- receipt.rejected ---  hàng đợi  <--  từ chối, chưa ghi gì
```

## Các bước

1. [Purchasing](../services/purchasing-service/src/main/java/com/hung/wms/purchaseorder/service/impl/PurchaseOrderReceiptServiceImpl.java) khóa đơn, kiểm tra lô, lấy số lượng từ đơn và người nhận từ JWT. Trong cùng transaction, service lưu phiếu, chuyển đơn sang `RECEIVING` và ghi message vào bảng `outbox_messages`. API trả 202 ngay.
2. Sau khi commit, message được gửi lên RabbitMQ. Gửi lỗi thì message vẫn nằm trong bảng, job `outbox` quét mỗi 10 giây và gửi lại tới khi được.
3. [Inventory](../services/inventory-service/src/main/java/com/hung/wms/inventory/listener/ReceiptRequestListener.java) nhận message. Phiếu, tồn theo lô, biến động và message trả lời được ghi trong một transaction.
4. [Purchasing](../services/purchasing-service/src/main/java/com/hung/wms/purchaseorder/listener/ReceiptAnswerListener.java) nhận câu trả lời rồi chuyển đơn sang `RECEIVED`, hoặc về `PENDING` kèm lý do trong `lastError`.

Giữa bước 3 và bước 4, tồn kho mới có thể đã hiện trong khi đơn vẫn ở `RECEIVING`. Giao diện hỏi lại đơn mỗi giây trong 15 giây đầu, sau đó mỗi 10 giây.

## Vì sao cần outbox?

Lưu đơn và gửi message là hai hệ thống khác nhau, không commit chung được. Gửi trước rồi lưu thì có thể gửi mà đơn không đổi. Lưu trước rồi gửi thì service có thể chết ở giữa và message mất luôn.

Outbox biến việc gửi thành một dòng trong DB của chính service. Đơn đổi trạng thái thì chắc chắn có message, đơn rollback thì message cũng mất theo. Nếu service chết sau khi gửi mà chưa kịp đánh dấu, message sẽ được gửi hai lần, nên bên nhận phải chịu được message trùng.

## Vì sao gửi trùng vẫn chỉ cộng kho một lần?

Có hai lớp chặn, mỗi lớp cho một loại trùng.

| Trùng kiểu gì | Chặn ở đâu |
|---|---|
| Cùng một message được giao lại | Khóa chính `(message_id, queue)` của `processed_messages`. Đã có dòng thì bỏ qua |
| Hai message khác nhau cho cùng một đơn, ví dụ người nhận bấm gửi lại | Khóa chính `inventory_receipts.order_id`. Phiếu đã có thì không cộng nữa, chỉ trả lời lại bằng phiếu đã ghi |

Ví dụ kho có 100 hộp và đơn nhập 10 hộp. Inventory đã ghi thành 110 rồi chết trước khi báo cho RabbitMQ. RabbitMQ giao lại message, Inventory thấy message đã xử lý và bỏ qua, kho vẫn là 110. Câu trả lời đã nằm trong outbox của Inventory nên vẫn được gửi đi.

Nếu lần đầu rollback thì dòng chống trùng cũng mất theo, nên lần sau cộng kho bình thường.

## Khi có sự cố

| Sự cố | Điều gì xảy ra |
|---|---|
| RabbitMQ tắt | Vẫn nhận hàng được, đơn ở `RECEIVING`. Message chờ trong outbox và tự gửi khi RabbitMQ chạy lại |
| Inventory tắt | Message chờ trong hàng đợi, kể cả khi RabbitMQ khởi động lại |
| Purchasing chết sau khi lưu | Message còn trong outbox, khởi động lại thì gửi tiếp |
| Lô trùng số nhưng khác hạn | Inventory rollback và trả lời từ chối, đơn về `PENDING` để sửa |
| Inventory gặp lỗi lạ, ví dụ DB lỗi | Thử lại 8 lần trong khoảng 5 phút. Vẫn lỗi thì message vào `wms.dead-letters`, đơn được đánh dấu cần kiểm tra |

## Khi nào người dùng cần làm gì?

`receiptOverdue` trong response của đơn là `true` khi quá 5 phút chưa có câu trả lời, hoặc khi Inventory đã bỏ cuộc. Đổi thời gian này bằng `wms.receipt.answer-timeout`.

| Trạng thái | Thao tác |
|---|---|
| `PENDING` | Nhận hàng. Nếu có `lastError` thì sửa lô theo lý do đó |
| `RECEIVING`, chưa quá hạn | Chờ. Bấm nhận lại với cùng nội dung thì trả về đơn hiện tại, không gửi thêm. Khác nội dung hoặc khác người thì 409 |
| `RECEIVING`, quá hạn | Người nhận ban đầu gửi lại bằng `POST .../receive/retry`, hoặc `ADMIN` hoặc `MANAGER` đối soát bằng `POST .../receive/reconcile` |
| `RECEIVED` | Đơn đã xong, nhận tiếp trả 409. Nếu có `lastError` thì đọc và kiểm tra lại lô |

Đối soát hỏi thẳng Inventory qua `GET /internal/receipts/{orderId}`. Đã có phiếu thì đơn thành `RECEIVED`, chưa có thì về `PENDING`.

**Phiếu cũ tới muộn.** Đơn có thể đã được đối soát về `PENDING`, hoặc đã nhận lại với lô khác. Kho chỉ ghi phiếu tới trước, và đơn đi theo đúng phiếu mà kho đã ghi. Nếu lô khác với lần gửi sau, `lastError` nhắc người dùng kiểm tra.

## Xem message ở đâu?

- Giao diện RabbitMQ ở `http://localhost:15672`. Chạy Docker thì dùng tài khoản `wms` và mật khẩu `RABBITMQ_PASSWORD` trong `.env`, chạy local thì `guest` / `guest`.
- Message chưa gửi được: `SELECT type, attempts, last_error FROM outbox_messages WHERE sent_at IS NULL`.
- Message bị bỏ cuộc: hàng đợi `wms.dead-letters`. Sửa nguyên nhân rồi cho người nhận gửi lại từ đơn, không cần chuyển message bằng tay.

Khi kiểm tra khôi phục, khởi động lại không kèm profile `seed`. Profile này tạo lại bảng, xóa cả phiếu đang chờ và lịch sử chống cộng trùng. Các kịch bản lỗi có script chạy sẵn, xem [testing.md](testing.md).
