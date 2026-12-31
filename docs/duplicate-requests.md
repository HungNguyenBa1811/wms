# Chống trùng khi request bị gửi lại

Người dùng bấm hai lần, hoặc mạng mất phản hồi rồi gửi lại, thì cùng một thao tác có thể tới server nhiều lần. Mỗi loại thao tác có cách chặn riêng.

| Thao tác | Cách chặn | Kết quả khi gửi lại |
|---|---|---|
| Tạo đơn, tạo nhà cung cấp | Header `Idempotency-Key` và bảng `create_requests` | Trả lại bản ghi đã tạo |
| Tạo danh mục, sản phẩm, kho, tài khoản | Khóa `UNIQUE` trên tên, mã, username hoặc email | 409 |
| Thêm item vào đơn | Khóa dòng đơn, mỗi sản phẩm chỉ có một dòng | 400 |
| Nhận hàng | Khóa dòng đơn ở Purchasing, `processed_messages` và khóa chính `inventory_receipts.order_id` ở Inventory | Kho chỉ cộng một lần, xem [nhận hàng](receive-po.md) |
| Tạo báo cáo ngày | Khóa `UNIQUE` theo ngày, kho và sản phẩm | Tạo lại từ đầu. Đang có lượt khác chạy thì có thể trả 409 |
| Sửa dữ liệu nền | Không cần, gửi lại vẫn ra cùng dữ liệu | 200 |
| Xóa | Bản ghi đã xóa mềm | 404 |

## Tạo đơn và nhà cung cấp

Hai đơn giống hệt nhau vẫn có thể là hai đơn thật, nên không thể so nội dung để đoán trùng. Bên gọi phải cho biết đây có phải cùng một lần bấm hay không.

1. Giao diện sinh một UUID khi mở biểu mẫu và gửi trong header `Idempotency-Key`. Bấm lưu lại vẫn dùng khóa đó.
2. Purchasing chèn khóa và nội dung request vào `create_requests`. Request đến sau với cùng khóa phải chờ request đầu kết thúc.
3. Server khóa dòng, đọc lại rồi quyết định:
   - `resource_id` còn trống: đây là lần đầu, tạo bản ghi rồi lưu ID vào dòng này.
   - Đã có `resource_id` và nội dung khớp: trả lại bản ghi cũ.
   - Nội dung khác: trả 409 với `code` là `REQUEST_KEY_REUSED`.

Dòng khóa và bản ghi mới nằm trong cùng transaction. Nếu tạo đơn thất bại thì khóa cũng rollback, người dùng sửa biểu mẫu rồi gửi lại được.

Code nằm ở [CreateRequestServiceImpl](../services/purchasing-service/src/main/java/com/hung/wms/common/service/impl/CreateRequestServiceImpl.java). Lời gọi `run` phải là lệnh đầu tiên của transaction, nếu không có thể đọc phải dữ liệu cũ hơn request đầu.

DB đang giữ dữ liệu cần thêm bảng `create_requests`, xem lệnh SQL trong [README](../README.md#gửi-lại-request-tạo-mới).

## Hai request tạo trùng mã cùng lúc

Kiểm tra trước khi lưu là chưa đủ, vì cả hai request có thể cùng thấy mã chưa tồn tại. Khóa `UNIQUE` trong DB mới là chốt chặn cuối.

Service dùng `saveAndFlush` để lỗi trùng xuất hiện ngay trong hàm lưu, rồi đổi `DataIntegrityViolationException` thành 409. Nếu chỉ dùng `save`, lỗi có thể xuất hiện lúc commit và thành 500.
