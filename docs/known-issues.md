# Hạn chế và việc còn lại

## Có thể gây sai dữ liệu

- **Sửa đúng lúc người khác xóa.** Danh mục, kho và nhà cung cấp có thể sống lại, vì lệnh sửa không khóa dòng. Phát hiện khi đọc code, chưa tái hiện bằng test. Sản phẩm không bị vì lệnh sửa đã khóa dòng.
- **Tạo sản phẩm đúng lúc danh mục bị xóa.** Sản phẩm có thể thuộc một danh mục đã xóa.
- **Hai người cùng sửa một bản ghi.** Người lưu sau ghi đè người lưu trước mà không được báo. Có thể xử lý bằng `@Version`.
- **Phiếu nhận cũ tới rất muộn.** Nếu đơn đã được đối soát rồi nhận lại với lô khác, kho giữ phiếu tới trước và đơn đi theo phiếu đó. `lastError` nhắc kiểm tra lại lô, nhưng chưa có cách sửa lô trên phần mềm. Nếu trong lúc đó đơn bị thêm item thì đơn không tự chuyển trạng thái, cần người kiểm tra.

## Chưa làm

- Nhận hàng từng phần, một item chia nhiều lô, xuất kho.
- Công cụ migration. Hiện phải chạy tay các lệnh SQL trong [README](../README.md).
- Thông báo khi đơn quá hạn. Hiện chỉ có log và trường `receiptOverdue`.
- Thu hồi token ngay khi khóa tài khoản. Token cũ dùng được tới khi hết hạn, mặc định 10 ngày.
- Màn hình xem message lỗi. Hiện phải mở giao diện RabbitMQ, và `wms.dead-letters` không tự dọn.
- RabbitMQ chỉ có một instance. Khi nó tắt, nhận hàng vẫn được nhưng phải chờ.
- Dọn bảng `create_requests`. Bảng này chỉ tăng.
- Bắt buộc gửi `Idempotency-Key`. Bên gọi không gửi khóa thì vẫn có thể tạo trùng.
- Bỏ bốn file Identity đang chép từ `common-jpa`: `BaseEntity`, `JpaAuditingConfig`, `ModelMapperConfig` và `ModelMapperCustomizer`.
