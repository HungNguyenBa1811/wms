# Hiệu năng truy vấn

Đo trên MySQL 8.0.45 ở máy cá nhân với dữ liệu sinh ra, không có tải đồng thời. Các con số dùng để so sánh trước và sau, không phải thời gian phản hồi thật của API.

## Các quyết định

| Vấn đề | Quyết định |
|---|---|
| Kiểm tra kho còn đơn mở phải quét cả bảng | Thêm index `purchase_orders(warehouse_id, status)` |
| Trang lô sắp theo hạn dùng bị lặp dòng | Tự thêm `id` vào cuối thứ tự sắp xếp |
| Trang lô sắp theo hạn dùng phải quét cả bảng | Hoãn thêm index vì làm chậm thao tác ghi |
| Tổng tồn tính từ lô chậm hơn lưu sẵn | Vẫn tính khi đọc, vì còn dưới mục tiêu 1 giây |

## Index kiểm tra đơn mở của kho

Bảng có 40.000 đơn, chia cho 100 kho. Số đo là trung vị.

| Phép đo | Trước | Sau |
|---|---:|---:|
| Kiểm tra kho đã nhận hết đơn | 63,2 ms, đọc 40.000 dòng | 1,6 ms, đọc 400 dòng |
| Thêm 500 đơn | 23,8 ms | 30,3 ms |
| Đổi trạng thái 500 đơn | 27,1 ms | 49,3 ms |

Đổi lại, thao tác ghi chậm hơn vì phải cập nhật thêm một index.

## Phân trang lô theo hạn dùng (FEFO)

Nhiều lô cùng hạn hoặc không có hạn thì MySQL không đảm bảo thứ tự giữa chúng. Trước khi sửa, ba trang đầu có 60 dòng nhưng chỉ có 37 lô khác nhau. Sau khi thêm `id ASC` vào cuối, 40.014 lô trên 41 trang đều đúng vị trí, không trùng và không thiếu.

Đã thử thêm index cho thứ tự này trên 40.000 lô:

| Phép đo | Trước | Sau |
|---|---:|---:|
| Trang đầu, chỉ tính SQL | 64,1 ms | 1,6 ms |
| Trang đầu, gọi qua Gateway | 94,3 ms | 69,7 ms |
| Trang thứ 1000, chỉ tính SQL | 203,3 ms | 213,3 ms |
| Tạo 500 lô mới | 60,9 ms | 81,7 ms |

Trang sâu không nhanh hơn, còn tạo lô chậm thêm 34% nên index này được hoãn.

## Tính tổng tồn khi đọc

Với 40.000 lô thuộc 1.000 nhóm kho và sản phẩm, trang đầu toàn hệ thống mất khoảng 285 ms để lấy dữ liệu và 293 ms để đếm. Nếu dữ liệu lớn hơn, hướng đã thử là đếm bằng `COUNT(DISTINCT warehouse_id, product_id)` và mở rộng index, tổng còn khoảng 179 ms.

Script đo và số liệu gốc nằm trong lịch sử Git, tại thư mục `docs/moc5` và `docs/db` của commit `d3e2955`.
