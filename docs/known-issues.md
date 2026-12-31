# Hạn chế và việc còn lại

## Có thể gây sai dữ liệu

- **Sửa đúng lúc người khác xóa.** Danh mục, kho và nhà cung cấp có thể sống lại, vì lệnh sửa không khóa dòng. Phát hiện khi đọc code, chưa tái hiện bằng test. Sản phẩm không bị vì lệnh sửa đã khóa dòng.
- **Tạo sản phẩm đúng lúc danh mục bị xóa.** Sản phẩm có thể thuộc một danh mục đã xóa.
- **Hai người cùng sửa một bản ghi.** Người lưu sau ghi đè người lưu trước mà không được báo. Có thể xử lý bằng `@Version`.
- **Phiếu nhận cũ tới rất muộn.** Nếu nó tới sau khi đơn đã được đối soát và nhận lại với lô khác, hệ thống trả 409 và giữ `RECEIVING`. Cần người kiểm tra biến động kho theo đơn.

## Chưa làm

- Nhận hàng từng phần, một item chia nhiều lô, xuất kho.
- Công cụ migration. Hiện phải chạy tay các lệnh SQL trong [README](../README.md).
- Thông báo khi đơn quá hạn. Hiện chỉ có log và trường `nextRetryAt`.
- Thu hồi token ngay khi khóa tài khoản. Token cũ dùng được tới khi hết hạn, mặc định 10 ngày.
- Dọn bảng `create_requests`. Bảng này chỉ tăng.
- Bắt buộc gửi `Idempotency-Key`. Bên gọi không gửi khóa thì vẫn có thể tạo trùng.
- Bỏ bốn file Identity đang chép từ `common-jpa`: `BaseEntity`, `JpaAuditingConfig`, `ModelMapperConfig` và `ModelMapperCustomizer`.
